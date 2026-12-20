package com.beimao.dcp

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.provider.Settings
import androidx.appcompat.app.AlertDialog

/**
 * 只负责跳转系统自带的“受管理设备信息”页面。
 * 不注入布局、不悬浮窗、不修改 SystemUI。
 */
object ManagedInfoCenter {

    /** AOSP Settings 中“受管理设备信息”页面的 action */
    private const val ACTION_ENTERPRISE_PRIVACY_SETTINGS =
        "android.settings.ENTERPRISE_PRIVACY_SETTINGS"

    private const val SETTINGS_PACKAGE = "com.android.settings"
    private const val ENTERPRISE_PRIVACY_ACTIVITY =
        "com.android.settings.Settings\$EnterprisePrivacySettingsActivity"

    /**
     * 依次尝试：
     * 1. 原生 Settings action：android.settings.ENTERPRISE_PRIVACY_SETTINGS
     * 2. 显式组件：com.android.settings/.Settings$EnterprisePrivacySettingsActivity
     * 3. 都打不开时弹出系统入口路径引导
     */
    fun openManagedDeviceInfo(activity: Activity): Boolean {
        if (tryStart(activity, Intent(ACTION_ENTERPRISE_PRIVACY_SETTINGS))) return true

        val componentIntent = Intent().setComponent(
            ComponentName(SETTINGS_PACKAGE, ENTERPRISE_PRIVACY_ACTIVITY)
        )
        if (tryStart(activity, componentIntent)) return true

        AlertDialog.Builder(activity)
            .setTitle("进入系统【受管理设备信息】")
            .setMessage(
                "当前系统未找到可直接打开的托管详情页，请手动进入：\n\n" +
                    "• 原生 Android / Pixel：设置 → 安全与隐私 → 更多安全与隐私设置 → 受管理设备信息\n" +
                    "• ColorOS：设置 → 隐私 / 安全 → 受管理设备信息，或 设置 → 关于本机 → 受管理设备信息\n" +
                    "• 查看短 / 长支持消息：设置 → 安全 → 设备管理应用 → 本应用"
            )
            .setPositiveButton("打开安全设置") { _, _ ->
                if (!tryStart(activity, Intent(Settings.ACTION_SECURITY_SETTINGS))) {
                    tryStart(activity, Intent(Settings.ACTION_SETTINGS))
                }
            }
            .setNeutralButton("打开设置") { _, _ ->
                tryStart(activity, Intent(Settings.ACTION_SETTINGS))
            }
            .setNegativeButton("取消", null)
            .show()
        return false
    }

    private fun tryStart(activity: Activity, intent: Intent): Boolean {
        return try {
            activity.startActivity(intent)
            true
        } catch (t: Throwable) {
            false
        }
    }
}