package com.example.medialearn

import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.medialearn.data.media.AndroidMediaContainerInspector
import com.example.medialearn.databinding.ActivityMediaExtractorBinding
import com.example.medialearn.domain.model.MediaContainerReportBlock
import com.example.medialearn.domain.usecase.BuildMediaContainerReportUseCase

class MediaExtractorActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMediaExtractorBinding
    private val reportBuilder = BuildMediaContainerReportUseCase()
    private val inspector by lazy { AndroidMediaContainerInspector(this) }

    private val mediaPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        inspectMedia(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMediaExtractorBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applySystemBars()
        renderIntro()
        binding.pickFileButton.setOnClickListener { openMediaPicker() }
    }

    private fun applySystemBars() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { view, insets ->
            val systemBars: Insets = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun renderIntro() {
        renderBlocks(
            listOf(
                MediaContainerReportBlock(
                    title = "先看清容器里装了什么",
                    detail = "选择一个本地 MP4 或其他媒体文件后，本页只做解封装观察：读取轨道、编码格式、时长和前几包视频 sample。"
                )
            )
        )
    }

    private fun openMediaPicker() {
        mediaPickerLauncher.launch(arrayOf("video/*", "audio/*"))
    }

    private fun inspectMedia(uri: Uri) {
        try {
            val report = reportBuilder(inspector.inspect(uri))
            renderBlocks(report)
        } catch (error: Exception) {
            Toast.makeText(this, "无法读取该媒体文件的轨道信息", Toast.LENGTH_SHORT).show()
        }
    }

    private fun renderBlocks(blocks: List<MediaContainerReportBlock>) {
        binding.reportList.removeAllViews()
        blocks.forEach { block ->
            binding.reportList.addView(createTextBlock(block.title, block.detail))
        }
    }

    private fun createTextBlock(title: String, detail: String): TextView {
        return TextView(this).apply {
            text = "$title\n$detail"
            textSize = 14f
            setTextColor(getColor(R.color.home_text_primary))
            setBackgroundResource(R.drawable.bg_learning_topic)
            setPadding(16.dp(), 12.dp(), 16.dp(), 12.dp())
            layoutParams = ViewGroup.MarginLayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 10.dp()
            }
        }
    }

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()
}
