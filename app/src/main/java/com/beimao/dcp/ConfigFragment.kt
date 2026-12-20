package com.beimao.dcp

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment

/**
 * 托管配置页：四项文本各自独立、支持自定义，仅本地保存并实时预览；
 * 不会自动写入系统，需返回概览页点击“应用配置”。
 */
class ConfigFragment : Fragment(R.layout.fragment_config) {

    private lateinit var etOrgName: EditText
    private lateinit var etShortMessage: EditText
    private lateinit var etLongMessage: EditText
    private lateinit var etLockScreen: EditText

    private lateinit var tvPreviewOrg: TextView
    private lateinit var tvPreviewShort: TextView
    private lateinit var tvPreviewLong: TextView
    private lateinit var tvPreviewLock: TextView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        etOrgName = view.findViewById(R.id.etOrgName)
        etShortMessage = view.findViewById(R.id.etShortMessage)
        etLongMessage = view.findViewById(R.id.etLongMessage)
        etLockScreen = view.findViewById(R.id.etLockScreen)

        tvPreviewOrg = view.findViewById(R.id.tvPreviewOrg)
        tvPreviewShort = view.findViewById(R.id.tvPreviewShort)
        tvPreviewLong = view.findViewById(R.id.tvPreviewLong)
        tvPreviewLock = view.findViewById(R.id.tvPreviewLock)

        val appContext = requireContext().applicationContext
        val config = DpcController.loadConfig(appContext)

        etOrgName.setText(config.orgName)
        etShortMessage.setText(config.shortMessage)
        etLongMessage.setText(config.longMessage)
        etLockScreen.setText(config.lockScreenInfo)

        etOrgName.doAfterTextChanged { text ->
            DpcController.saveOrgName(appContext, text?.toString().orEmpty())
            updatePreview()
        }
        etShortMessage.doAfterTextChanged { text ->
            DpcController.saveShortMessage(appContext, text?.toString().orEmpty())
            updatePreview()
        }
        etLongMessage.doAfterTextChanged { text ->
            DpcController.saveLongMessage(appContext, text?.toString().orEmpty())
            updatePreview()
        }
        etLockScreen.doAfterTextChanged { text ->
            DpcController.saveLockScreenInfo(appContext, text?.toString().orEmpty())
            updatePreview()
        }

        updatePreview()
    }

    private fun updatePreview() {
        tvPreviewOrg.text = previewValue(etOrgName.text?.toString())
        tvPreviewShort.text = previewValue(etShortMessage.text?.toString())
        tvPreviewLong.text = previewValue(etLongMessage.text?.toString())
        tvPreviewLock.text = previewValue(etLockScreen.text?.toString())
    }

    private fun previewValue(raw: String?): String {
        val value = raw?.trim().orEmpty()
        return value.ifEmpty { "（空，应用时将使用默认文案）" }
    }
}