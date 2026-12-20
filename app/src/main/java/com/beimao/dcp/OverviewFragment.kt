package com.beimao.dcp

import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import rikka.shizuku.Shizuku

/**
 * 概览页：展示 Shizuku 与设备所有者状态，提供“应用配置”和“跳转系统托管详情”快捷操作。
 */
class OverviewFragment : Fragment(R.layout.fragment_overview) {

    private lateinit var tvShizukuStatus: TextView
    private lateinit var tvShizukuDetail: TextView
    private lateinit var tvOwnerStatus: TextView
    private lateinit var tvOwnerDetail: TextView
    private lateinit var btnApplyConfig: MaterialButton
    private lateinit var btnOpenManagedInfo: MaterialButton

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        view?.post { if (isAdded) updateStatus() }
    }
    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        view?.post { if (isAdded) updateStatus() }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvShizukuStatus = view.findViewById(R.id.tvShizukuStatus)
        tvShizukuDetail = view.findViewById(R.id.tvShizukuDetail)
        tvOwnerStatus = view.findViewById(R.id.tvOwnerStatus)
        tvOwnerDetail = view.findViewById(R.id.tvOwnerDetail)
        btnApplyConfig = view.findViewById(R.id.btnApplyConfig)
        btnOpenManagedInfo = view.findViewById(R.id.btnOpenManagedInfo)

        btnApplyConfig.setOnClickListener { onApplyClicked() }
        btnOpenManagedInfo.setOnClickListener { onOpenManagedClicked() }
        updateStatus()
    }

    override fun onResume() {
        super.onResume()
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        updateStatus()
    }

    override fun onPause() {
        Shizuku.removeBinderReceivedListener(binderReceivedListener)
        Shizuku.removeBinderDeadListener(binderDeadListener)
        super.onPause()
    }

    private fun onApplyClicked() {
        val main = activity as? MainActivity ?: return
        if (main.isBusy() || !btnApplyConfig.isEnabled) return

        btnApplyConfig.isEnabled = false
        btnApplyConfig.text = "正在应用…"

        main.requestApplyConfig { success, error ->
            if (!isAdded) return@requestApplyConfig
            btnApplyConfig.isEnabled = true
            btnApplyConfig.text = getString(R.string.overview_action_apply)

            val message = if (success) "配置已应用到系统" else "应用失败：${error ?: "未知错误"}"
            Snackbar.make(requireView(), message, Snackbar.LENGTH_LONG).show()
            updateStatus()
        }
    }

    private fun onOpenManagedClicked() {
        if (!DpcController.isDeviceOwner(requireContext())) {
            Snackbar.make(requireView(), "请先点击“应用配置”激活设备所有者", Snackbar.LENGTH_SHORT).show()
            return
        }
        ManagedInfoCenter.openManagedDeviceInfo(requireActivity())
    }

    private fun updateStatus() {
        if (!isAdded) return
        val context = requireContext().applicationContext

        val running = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        val granted = running && runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        val uid = if (running) runCatching { Shizuku.getUid() }.getOrDefault(-1) else -1

        tvShizukuStatus.text = when {
            !running -> getString(R.string.overview_status_not_running)
            !granted -> getString(R.string.overview_status_running_unauthorized)
            else -> getString(R.string.overview_status_running_authorized)
        }

        tvShizukuDetail.text = when {
            !running -> "请先启动 Shizuku 服务（无线调试 / ADB）"
            uid == 2000 -> "身份：ADB shell（uid 2000）"
            uid == 0 -> "身份：root（uid 0）"
            else -> "身份：uid $uid"
        }

        val owner = DpcController.isDeviceOwner(context)
        tvOwnerStatus.text = if (owner) {
            getString(R.string.overview_status_owner_active)
        } else {
            getString(R.string.overview_status_owner_inactive)
        }

        tvOwnerDetail.text = if (owner) {
            "当前组织：${DpcController.readOrganizationName(context)}"
        } else {
            "点击“应用配置”，通过 Shizuku 激活并写入四项文本"
        }
    }
}