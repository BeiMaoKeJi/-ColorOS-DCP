package com.beimao.dcp

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar

/**
 * 操作管理页：展示当前设备托管状态，并提供“移除设备所有者”操作。
 * 移除失败时会捕获异常并在页面下方显示原因。
 */
class OperationsFragment : Fragment(R.layout.fragment_operations) {

    private lateinit var tvOperationOwner: TextView
    private lateinit var tvOperationAdmin: TextView
    private lateinit var tvOperationOrg: TextView
    private lateinit var btnRemoveDeviceOwner: MaterialButton
    private lateinit var cardOperationResult: MaterialCardView
    private lateinit var tvOperationResult: TextView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvOperationOwner = view.findViewById(R.id.tvOperationOwner)
        tvOperationAdmin = view.findViewById(R.id.tvOperationAdmin)
        tvOperationOrg = view.findViewById(R.id.tvOperationOrg)
        btnRemoveDeviceOwner = view.findViewById(R.id.btnRemoveDeviceOwner)
        cardOperationResult = view.findViewById(R.id.cardOperationResult)
        tvOperationResult = view.findViewById(R.id.tvOperationResult)

        btnRemoveDeviceOwner.setOnClickListener { onRemoveClicked() }
        updateStatus()
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun onRemoveClicked() {
        val context = requireContext().applicationContext
        if (!DpcController.isDeviceOwner(context) && !DpcController.isAdminActive(context)) {
            showResult(getString(R.string.operations_not_owner))
            updateStatus()
            return
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.operations_dialog_title)
            .setMessage(R.string.operations_dialog_message)
            .setNegativeButton("取消", null)
            .setPositiveButton(R.string.operations_dialog_confirm) { _, _ -> performRemove() }
            .show()
    }

    private fun performRemove() {
        val view = view ?: return
        val context = requireContext().applicationContext

        try {
            val ok = DpcController.clearDeviceOwner(context)
            if (ok) {
                showResult(getString(R.string.operations_removed))
                Snackbar.make(view, R.string.operations_removed, Snackbar.LENGTH_SHORT).show()
            } else {
                showResult(
                    getString(
                        R.string.operations_remove_failed,
                        DpcController.lastError ?: "未知错误"
                    )
                )
            }
        } catch (t: Throwable) {
            showResult(
                getString(
                    R.string.operations_remove_failed,
                    t.message ?: t.javaClass.simpleName
                )
            )
        }

        updateStatus()
    }

    private fun updateStatus() {
        if (!isAdded) return
        val context = requireContext().applicationContext

        val owner = DpcController.isDeviceOwner(context)
        tvOperationOwner.text = if (owner) {
            getString(R.string.overview_status_owner_active)
        } else {
            getString(R.string.overview_status_owner_inactive)
        }
        tvOperationAdmin.text = if (DpcController.isAdminActive(context)) "已激活" else "未激活"
        tvOperationOrg.text = DpcController.readOrganizationName(context)
    }

    private fun showResult(message: String) {
        cardOperationResult.visibility = View.VISIBLE
        tvOperationResult.text = message
    }
}