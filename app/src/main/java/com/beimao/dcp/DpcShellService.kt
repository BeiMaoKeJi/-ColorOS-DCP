package com.beimao.dcp

import android.content.ComponentName
import android.content.Context
import android.os.IBinder
import androidx.annotation.Keep
import java.lang.reflect.InvocationTargetException
import java.util.concurrent.TimeUnit

/**
 * Shizuku UserService：运行在由 Shizuku 启动的独立进程中，
 * 身份与 Shizuku 服务一致（ADB 启动时为 shell uid 2000，root 启动时为 uid 0）。
 *
 * 该进程不受 Android 非 SDK 接口访问限制，因此可以：
 *   1. 从 ServiceManager 取到系统 device_policy 服务的 Binder；
 *   2. 通过 IDevicePolicyManager 代理调用 setActiveAdmin + setDeviceOwner。
 *
 * 这与 `adb shell dpm set-device-owner <component>` 内部执行的 Binder 调用完全一致，
 * 只是不 fork 命令行进程，也不依赖 Dhizuku 等第三方桥接应用。
 *
 * 注意：这里只负责“激活”设备所有者；应用成为设备所有者后的所有 DPC 配置，
 * 都在 DpcController 中通过公开的 DevicePolicyManager API 完成。
 */
@Keep
class DpcShellService : IDpcShellService.Stub {

    @Keep
    constructor() : super()

    /** Shizuku v13 会优先使用带 Context 的构造函数 */
    @Keep
    @Suppress("unused", "UNUSED_PARAMETER")
    constructor(context: Context) : super()

    /** Shizuku 约定：解除绑定时调用，用于结束 UserService 进程 */
    override fun destroy() {
        System.exit(0)
    }

    /**
     * 将 component 设为设备所有者（仅主用户 userId = 0）。
     *
     * @return null 表示成功；非 null 为错误信息（可直接展示到界面）
     */
    override fun setDeviceOwner(component: ComponentName, userId: Int): String? {
        return try {
            val proxy = devicePolicyProxy()

            // 第一步：先把接收器注册为激活的设备管理员。
            // dpm set-device-owner 内部同样先调用 setActiveAdmin(component, true, userId)。
            invokeSetActiveAdmin(proxy, component, userId)

            // 第二步：设置设备所有者
            val ok = invokeSetDeviceOwner(proxy, component, userId)
            if (ok) null else "系统返回 false：setDeviceOwner 失败"
        } catch (t: Throwable) {
            // 反射调用会把被调方法抛出的业务异常包装在 InvocationTargetException 中
            val cause = (t as? InvocationTargetException)?.targetException ?: t
            val binderError = cause.message ?: cause.toString()

            // 兜底：无论反射路径因为什么失败（方法签名变化、权限校验细节差异等），
            // 都在同一个 shell 身份进程里执行一次系统官方的 dpm set-device-owner 命令。
            // 这与手动执行 `adb shell dpm set-device-owner <component>` 完全等价，
            // 仍然只依赖 Shizuku 提供的 ADB shell 权限。
            val dpmError = runDpmSetDeviceOwner(component)
            if (dpmError == null) {
                null
            } else {
                "Binder 路径：$binderError\nDPM 命令：$dpmError"
            }
        }
    }

    /** 兼容不同 Android 版本的 setActiveAdmin 签名 */
    private fun invokeSetActiveAdmin(proxy: Any, component: ComponentName, userId: Int) {
        val candidates = proxy.javaClass.methods.filter {
            it.name == "setActiveAdmin" &&
                it.parameterTypes.isNotEmpty() &&
                it.parameterTypes[0] == ComponentName::class.java
        }

        // Android 16+：setActiveAdmin(ComponentName, boolean refreshing, int userHandle, String provisioningContext)
        candidates.firstOrNull {
            it.parameterTypes.size == 4 &&
                it.parameterTypes[1] == Boolean::class.javaPrimitiveType &&
                it.parameterTypes[2] == Int::class.javaPrimitiveType &&
                it.parameterTypes[3] == String::class.java
        }?.let { method ->
            method.isAccessible = true
            method.invoke(proxy, component, true, userId, null)
            return
        }

        // Android 7 ~ 15：setActiveAdmin(ComponentName, boolean refreshing, int userHandle)
        candidates.firstOrNull {
            it.parameterTypes.size == 3 &&
                it.parameterTypes[1] == Boolean::class.javaPrimitiveType &&
                it.parameterTypes[2] == Int::class.javaPrimitiveType
        }?.let { method ->
            method.isAccessible = true
            method.invoke(proxy, component, true, userId)
            return
        }

        throw NoSuchMethodException("IDevicePolicyManager.setActiveAdmin 没有可用的重载")
    }

    /**
     * 兜底方案：在 UserService（shell 身份）进程中执行系统官方 dpm 命令。
     * 与手动执行 `adb shell dpm set-device-owner <component>` 等价。
     */
    private fun runDpmSetDeviceOwner(component: ComponentName): String? {
        return try {
            // 使用 /system/bin 下的绝对路径，避免 UserService 进程 PATH 不一致
            val command = "/system/bin/dpm set-device-owner ${component.flattenToString()} 2>&1"
            val process = ProcessBuilder("/system/bin/sh", "-c", command)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().use { it.readText() }.trim()
            val finished = process.waitFor(20, TimeUnit.SECONDS)
            if (!finished) {
                process.destroy()
                return "dpm 命令执行超时"
            }
            if (output.contains("Success", ignoreCase = true)) {
                null
            } else {
                output.ifEmpty { "dpm 命令退出码 ${process.exitValue()}" }
            }
        } catch (t: Throwable) {
            t.message ?: t.toString()
        }
    }

    /**
     * 获取系统 device_policy 服务的 IDevicePolicyManager 代理。
     * 只能在 Shizuku UserService 进程中调用。
     */
    private fun devicePolicyProxy(): Any {
        val serviceManager = Class.forName("android.os.ServiceManager")
        val getService = serviceManager.getDeclaredMethod("getService", String::class.java)
        getService.isAccessible = true
        val binder = getService.invoke(null, "device_policy") as? IBinder
            ?: throw IllegalStateException("无法获取系统 device_policy 服务")

        val stub = Class.forName("android.app.admin.IDevicePolicyManager\$Stub")
        val asInterface = stub.getDeclaredMethod("asInterface", IBinder::class.java)
        asInterface.isAccessible = true
        return asInterface.invoke(null, binder)
            ?: throw IllegalStateException("无法创建 IDevicePolicyManager 代理")
    }

    /**
     * setDeviceOwner 在不同 Android 版本上的签名不同，这里按存在的重载依次兼容：
     *
     * - Android 14+：
     *   setDeviceOwner(ComponentName who, int userId, boolean setProfileOwnerOnCurrentUserIfNecessary)
     * - Android 13：
     *   setDeviceOwner(ComponentName who, String ownerName, int userId, boolean setProfileOwnerOnCurrentUserIfNecessary)
     * - Android 12 及更早：
     *   setDeviceOwner(ComponentName who, String ownerName, int userId)
     */
    private fun invokeSetDeviceOwner(proxy: Any, component: ComponentName, userId: Int): Boolean {
        val candidates = proxy.javaClass.methods.filter {
            it.name == "setDeviceOwner" &&
                it.parameterTypes.isNotEmpty() &&
                it.parameterTypes[0] == ComponentName::class.java
        }

        // Android 14+
        candidates.firstOrNull {
            it.parameterTypes.size == 3 &&
                it.parameterTypes[1] == Int::class.javaPrimitiveType &&
                it.parameterTypes[2] == Boolean::class.javaPrimitiveType
        }?.let { method ->
            method.isAccessible = true
            return (method.invoke(proxy, component, userId, true) as? Boolean) ?: false
        }

        // Android 13
        candidates.firstOrNull {
            it.parameterTypes.size == 4 &&
                it.parameterTypes[1] == String::class.java &&
                it.parameterTypes[2] == Int::class.javaPrimitiveType &&
                it.parameterTypes[3] == Boolean::class.javaPrimitiveType
        }?.let { method ->
            method.isAccessible = true
            return (method.invoke(proxy, component, null, userId, true) as? Boolean) ?: false
        }

        // Android 12 及更早
        candidates.firstOrNull {
            it.parameterTypes.size == 3 &&
                it.parameterTypes[1] == String::class.java &&
                it.parameterTypes[2] == Int::class.javaPrimitiveType
        }?.let { method ->
            method.isAccessible = true
            return (method.invoke(proxy, component, null, userId) as? Boolean) ?: false
        }

        throw IllegalStateException("当前系统上没有找到可用的 setDeviceOwner 方法")
    }
}