package com.beimao.dcp

import android.content.ComponentName
import android.content.ServiceConnection
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.IBinder
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import rikka.shizuku.Shizuku
import java.util.concurrent.Executors

/**
 * 单 Activity + 底部导航四页结构：
 * 概览 / 托管配置 / 操作管理 / 关于。
 *
 * Shizuku 激活与配置提交入口集中在这里，供概览页调用。
 */
class MainActivity : AppCompatActivity() {

    private lateinit var navBar: BottomNavigationView

    private val executor = Executors.newSingleThreadExecutor()

    /** 等待“应用配置”结果的回调（授权、绑定、激活完成后触发） */
    private var pendingApplyCallback: ((Boolean, String?) -> Unit)? = null

    private var isBinding = false

    private val shellServiceArgs: Shizuku.UserServiceArgs by lazy {
        Shizuku.UserServiceArgs(ComponentName(packageName, DpcShellService::class.java.name))
            .daemon(false)
            .processNameSuffix("dpc")
            .debuggable((applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0)
            .version(3)
    }

    private val permissionListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode != REQUEST_SHIZUKU_PERMISSION) return@OnRequestPermissionResultListener
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                startBindAndActivate()
            } else {
                finishApply(false, "Shizuku 授权被拒绝")
            }
        }

    private val shellServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            if (service == null || !service.pingBinder()) {
                isBinding = false
                finishApply(false, "连接 Shizuku shell 服务失败：无效 Binder")
                return
            }

            val shell = IDpcShellService.Stub.asInterface(service)
            val admin = DpcController.adminComponent(this@MainActivity)

            executor.execute {
                val error: String? = try {
                    shell.setDeviceOwner(admin, 0)
                } catch (t: Throwable) {
                    t.message ?: t.toString()
                }

                runOnUiThread {
                    isBinding = false
                    if (isDestroyed) {
                        unbindShellService()
                        return@runOnUiThread
                    }

                    when {
                        error == null && DpcController.isDeviceOwner(this@MainActivity) -> {
                            val ok = DpcController.applyConfig(this@MainActivity)
                            finishApply(ok, if (ok) null else DpcController.lastError)
                        }
                        error == null -> finishApply(false, "设置命令已返回，但系统尚未确认设备所有者身份，请稍后重试")
                        else -> finishApply(false, error)
                    }
                    unbindShellService()
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            isBinding = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        navBar = findViewById(R.id.navBar)

        val initialNav = savedInstanceState?.getInt(KEY_NAV, R.id.nav_overview) ?: R.id.nav_overview
        navBar.selectedItemId = initialNav
        if (savedInstanceState == null) {
            showPage(initialNav)
        }
        navBar.setOnItemSelectedListener { item ->
            showPage(item.itemId)
            true
        }

        Shizuku.addRequestPermissionResultListener(permissionListener)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (::navBar.isInitialized) {
            outState.putInt(KEY_NAV, navBar.selectedItemId)
        }
    }

    override fun onDestroy() {
        runCatching { Shizuku.removeRequestPermissionResultListener(permissionListener) }
        unbindShellService()
        executor.shutdown()
        super.onDestroy()
    }

    private fun showPage(itemId: Int) {
        val fragment = when (itemId) {
            R.id.nav_config -> ConfigFragment()
            R.id.nav_operations -> OperationsFragment()
            R.id.nav_about -> AboutFragment()
            else -> OverviewFragment()
        }
        supportFragmentManager.beginTransaction()
            .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    // ---------------- 供概览页调用的“应用配置”逻辑 ----------------

    /**
     * 应用当前保存的四项文本配置：
     * - 已是设备所有者：直接调用官方 DPM API 写入；
     * - 尚未激活：申请 Shizuku 权限 → 绑定 UserService → setDeviceOwner → 写入配置。
     */
    fun requestApplyConfig(callback: (Boolean, String?) -> Unit) {
        if (isBinding) {
            callback(false, "正在执行中，请稍候")
            return
        }

        if (DpcController.isDeviceOwner(this)) {
            val ok = DpcController.applyConfig(this)
            callback(ok, if (ok) null else DpcController.lastError)
            return
        }

        if (!isShizukuRunning()) {
            callback(false, "Shizuku 服务未运行，请先启动 Shizuku")
            return
        }

        if (Shizuku.isPreV11()) {
            callback(false, "当前 Shizuku 版本过旧，需要 v11 及以上")
            return
        }

        if (!hasShizukuPermission()) {
            if (runCatching { Shizuku.shouldShowRequestPermissionRationale() }.getOrDefault(false)) {
                callback(false, "Shizuku 权限已被拒绝，请在 Shizuku 中手动允许本应用")
                return
            }

            pendingApplyCallback = callback
            runCatching { Shizuku.requestPermission(REQUEST_SHIZUKU_PERMISSION) }
                .onFailure {
                    finishApply(false, "请求 Shizuku 授权失败：${it.message ?: it.toString()}")
                }
            return
        }

        pendingApplyCallback = callback
        startBindAndActivate()
    }

    fun isBusy(): Boolean = isBinding

    private fun startBindAndActivate() {
        if (pendingApplyCallback == null) return
        isBinding = true
        try {
            Shizuku.bindUserService(shellServiceArgs, shellServiceConnection)
        } catch (t: Throwable) {
            isBinding = false
            finishApply(false, "绑定 Shizuku UserService 失败：${t.message ?: t.toString()}")
        }
    }

    private fun finishApply(success: Boolean, error: String?) {
        val callback = pendingApplyCallback
        pendingApplyCallback = null
        callback?.invoke(success, error)
    }

    private fun isShizukuRunning(): Boolean =
        runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    private fun hasShizukuPermission(): Boolean =
        runCatching { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }
            .getOrDefault(false)

    private fun unbindShellService() {
        runCatching { Shizuku.unbindUserService(shellServiceArgs, shellServiceConnection, true) }
    }

    companion object {
        private const val REQUEST_SHIZUKU_PERMISSION = 1001
        private const val KEY_NAV = "nav_item"
    }
}