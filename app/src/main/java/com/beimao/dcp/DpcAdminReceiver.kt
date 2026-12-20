package com.beimao.dcp

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent

/**
 * 设备管理员接收器。
 *
 * 仅作为 DevicePolicyManager 的设备管理员组件占位；
 * 不再自动回写文案配置，避免后台强制同步。
 */
class DpcAdminReceiver : DeviceAdminReceiver() {
    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
    }
}