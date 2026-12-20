package com.beimao.dcp

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.os.Build

/**
 * DPC 文本配置与官方 DevicePolicyManager API 封装。
 *
 * 四项文案彼此独立、均支持自定义，只有用户主动点击“应用配置”时才会写入系统，
 * 不会在后台自动同步。
 */
object DpcController {

    const val DEFAULT_ORG_NAME = "星辉网络科技有限公司"
    const val DEFAULT_SHORT_MESSAGE = "星辉网络科技有限公司 设备管控终端"
    const val DEFAULT_LONG_MESSAGE =
        "本设备归星辉网络科技有限公司所有，IT管理员可监控、管理设备设置、企业权限、应用、数据及位置信息，如需咨询请联系管理员。"
    const val DEFAULT_LOCK_SCREEN = "星辉网络科技有限公司 设备管控终端"

    private const val PREFS_NAME = "dpc_demo_prefs"
    private const val KEY_ORG_NAME = "org_name"
    private const val KEY_SHORT_MESSAGE = "short_message"
    private const val KEY_LONG_MESSAGE = "long_message"
    private const val KEY_LOCK_SCREEN = "lock_screen_info"

    data class DpcTextConfig(
        val orgName: String,
        val shortMessage: String,
        val longMessage: String,
        val lockScreenInfo: String
    )

    /** 最近一次操作失败的原因，供界面状态提示使用 */
    var lastError: String? = null
        private set

    // ---------- 四项独立文本配置（本地保存，不自动写入系统） ----------

    fun loadConfig(context: Context): DpcTextConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return DpcTextConfig(
            orgName = prefs.getString(KEY_ORG_NAME, null)?.trim().orEmpty()
                .ifEmpty { DEFAULT_ORG_NAME },
            shortMessage = prefs.getString(KEY_SHORT_MESSAGE, null)?.trim().orEmpty()
                .ifEmpty { DEFAULT_SHORT_MESSAGE },
            longMessage = prefs.getString(KEY_LONG_MESSAGE, null)?.trim().orEmpty()
                .ifEmpty { DEFAULT_LONG_MESSAGE },
            lockScreenInfo = prefs.getString(KEY_LOCK_SCREEN, null)?.trim().orEmpty()
                .ifEmpty { DEFAULT_LOCK_SCREEN }
        )
    }

    fun saveOrgName(context: Context, value: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_ORG_NAME, value).apply()
    }

    fun saveShortMessage(context: Context, value: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_SHORT_MESSAGE, value).apply()
    }

    fun saveLongMessage(context: Context, value: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_LONG_MESSAGE, value).apply()
    }

    fun saveLockScreenInfo(context: Context, value: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_LOCK_SCREEN, value).apply()
    }

    // ---------- DPM 基础方法 ----------

    fun dpm(context: Context): DevicePolicyManager =
        context.getSystemService(DevicePolicyManager::class.java)

    fun adminComponent(context: Context): ComponentName =
        ComponentName(context.applicationContext, DpcAdminReceiver::class.java)

    fun isDeviceOwner(context: Context): Boolean =
        runCatching { dpm(context).isDeviceOwnerApp(context.packageName) }.getOrDefault(false)

    fun isAdminActive(context: Context): Boolean =
        runCatching { dpm(context).isAdminActive(adminComponent(context)) }.getOrDefault(false)

    /**
     * 将四项文本配置通过官方 DevicePolicyManager API 写入系统。
     * 空白项会回退为对应的默认文案。
     */
    fun applyConfig(context: Context, config: DpcTextConfig = loadConfig(context)): Boolean {
        return try {
            val dpm = dpm(context)
            if (!dpm.isDeviceOwnerApp(context.packageName)) {
                lastError = "当前应用不是设备所有者"
                return false
            }

            val admin = adminComponent(context)
            val orgName = config.orgName.trim().ifEmpty { DEFAULT_ORG_NAME }
            val shortMessage = config.shortMessage.trim().ifEmpty { DEFAULT_SHORT_MESSAGE }
            val longMessage = config.longMessage.trim().ifEmpty { DEFAULT_LONG_MESSAGE }
            val lockScreenInfo = config.lockScreenInfo.trim().ifEmpty { DEFAULT_LOCK_SCREEN }

            // 组织名称：系统“受管理设备信息”与企业托管弹窗读取
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                dpm.setOrganizationName(admin, orgName)
            }

            // 短支持消息：受限设置弹窗、设备管理应用详情等
            dpm.setShortSupportMessage(admin, shortMessage)

            // 长支持消息：设备管理应用详情页
            dpm.setLongSupportMessage(admin, longMessage)

            // 锁屏提示文字：设备所有者锁屏信息（展示受系统锁屏策略限制）
            dpm.setDeviceOwnerLockScreenInfo(admin, lockScreenInfo)

            lastError = null
            true
        } catch (t: Throwable) {
            lastError = t.message ?: t.toString()
            false
        }
    }

    /** 移除设备所有者配置；若只是激活的设备管理员，则移除管理员 */
    fun clearDeviceOwner(context: Context): Boolean {
        return try {
            val dpm = dpm(context)
            val admin = adminComponent(context)

            when {
                dpm.isDeviceOwnerApp(context.packageName) -> {
                    runCatching { dpm.setOrganizationName(admin, null) }
                    runCatching { dpm.setShortSupportMessage(admin, null) }
                    runCatching { dpm.setLongSupportMessage(admin, null) }
                    runCatching { dpm.setDeviceOwnerLockScreenInfo(admin, null) }

                    @Suppress("DEPRECATION")
                    dpm.clearDeviceOwnerApp(context.packageName)
                }

                dpm.isAdminActive(admin) -> dpm.removeActiveAdmin(admin)

                else -> {
                    lastError = "当前应用不是设备所有者，也不是已激活的设备管理员"
                    return false
                }
            }

            lastError = null
            true
        } catch (t: Throwable) {
            lastError = t.message ?: t.toString()
            false
        }
    }

    // ---------- 读取系统当前生效的值 ----------

    fun readOrganizationName(context: Context): String {
        if (!isDeviceOwner(context)) return "（未激活）"
        val value = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                dpm(context).getOrganizationName(adminComponent(context))?.toString()
            } else null
        }.getOrNull()
        return value?.takeIf { it.isNotEmpty() } ?: "（未设置）"
    }

    fun readShortSupportMessage(context: Context): String {
        if (!isDeviceOwner(context)) return "（未激活）"
        val value = runCatching {
            dpm(context).getShortSupportMessage(adminComponent(context))?.toString()
        }.getOrNull()
        return value?.takeIf { it.isNotEmpty() } ?: "（未设置）"
    }

    fun readLongSupportMessage(context: Context): String {
        if (!isDeviceOwner(context)) return "（未激活）"
        val value = runCatching {
            dpm(context).getLongSupportMessage(adminComponent(context))?.toString()
        }.getOrNull()
        return value?.takeIf { it.isNotEmpty() } ?: "（未设置）"
    }

    fun readLockScreenInfo(context: Context): String {
        if (!isDeviceOwner(context)) return "（未激活）"
        val value = runCatching {
            dpm(context).getDeviceOwnerLockScreenInfo()?.toString()
        }.getOrNull()
        return value?.takeIf { it.isNotEmpty() } ?: "（未设置）"
    }
}