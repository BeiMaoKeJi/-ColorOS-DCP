package com.beimao.dcp

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar

/**
 * 关于页：项目名、仓库名、GitHub 链接与免责声明。
 */
class AboutFragment : Fragment(R.layout.fragment_about) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tvRepoUrl: TextView = view.findViewById(R.id.tvRepoUrl)
        val btnOpenGithub: MaterialButton = view.findViewById(R.id.btnOpenGithub)

        tvRepoUrl.text = REPO_URL
        tvRepoUrl.setOnClickListener { openGithub() }
        btnOpenGithub.setOnClickListener { openGithub() }
    }

    private fun openGithub() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(REPO_URL)))
        } catch (t: Throwable) {
            Snackbar.make(requireView(), "无法打开链接，请手动访问：$REPO_URL", Snackbar.LENGTH_LONG).show()
        }
    }

    companion object {
        // 项目 GitHub 仓库地址
        private const val REPO_URL = "https://github.com/BeiMaoKeJi/-ColorOS-DCP"
    }
}