package com.example.medialearn

import android.os.Bundle
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.medialearn.data.H26xLearningRepositoryImpl
import com.example.medialearn.databinding.ActivityH265Binding
import com.example.medialearn.domain.model.H26xCodecCapability
import com.example.medialearn.domain.model.H26xLesson
import com.example.medialearn.domain.model.H26xNalUnit
import com.example.medialearn.domain.usecase.GetH26xLessonsUseCase
import com.example.medialearn.domain.usecase.GetH26xSampleStreamsUseCase
import com.example.medialearn.domain.usecase.ParseH26xAnnexBNalUnitsUseCase
import com.example.medialearn.presentation.h26x.H26xCodecCapabilityReader

class h265Activity : AppCompatActivity() {
    private lateinit var binding: ActivityH265Binding

    private val repository = H26xLearningRepositoryImpl()
    private val getLessonsUseCase = GetH26xLessonsUseCase(repository)
    private val getSampleStreamsUseCase = GetH26xSampleStreamsUseCase(repository)
    private val parseNalUnitsUseCase = ParseH26xAnnexBNalUnitsUseCase()
    private val capabilityReader = H26xCodecCapabilityReader()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityH265Binding.inflate(layoutInflater)
        setContentView(binding.root)
        applySystemBars()
        renderLessons(getLessonsUseCase())
        renderCodecCapabilities(capabilityReader.read())
        renderSampleNalUnits()
    }

    private fun applySystemBars() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { view, insets ->
            val systemBars: Insets = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun renderLessons(lessons: List<H26xLesson>) {
        binding.lessonList.removeAllViews()
        lessons.forEach { lesson ->
            binding.lessonList.addView(createTextBlock(lesson.title, lesson.detail))
        }
    }

    private fun renderCodecCapabilities(capabilities: List<H26xCodecCapability>) {
        binding.codecCapabilityList.removeAllViews()
        capabilities.forEach { capability ->
            val detail = buildString {
                append("MIME：")
                append(capability.codec.mimeType)
                append("\n编码：")
                append(if (capability.canEncode) "支持" else "不支持")
                append("，解码：")
                append(if (capability.canDecode) "支持" else "不支持")
            }
            binding.codecCapabilityList.addView(createTextBlock(capability.codec.displayName, detail))
        }
    }

    private fun renderSampleNalUnits() {
        binding.nalUnitList.removeAllViews()
        getSampleStreamsUseCase().forEach { sample ->
            // 这里解析的是教学用裸码流；真实摄像头编码会从 MediaCodec 输出同类 NALU，再交给文件封装或网络发送。
            val nalUnits = parseNalUnitsUseCase(sample.codec, sample.bytes)
            binding.nalUnitList.addView(createTextBlock(sample.codec.displayName, sample.bytes.toHexText()))
            nalUnits.forEach { nalUnit ->
                binding.nalUnitList.addView(createNalUnitView(nalUnit))
            }
        }
    }

    private fun createNalUnitView(nalUnit: H26xNalUnit): TextView {
        val title = "NALU ${nalUnit.index}：type=${nalUnit.nalType}"
        val detail = buildString {
            append("起始码长度：")
            append(nalUnit.startCodeSize)
            append(" 字节，负载长度：")
            append(nalUnit.payloadSize)
            append(" 字节\n")
            append(nalUnit.description)
        }
        return createTextBlock(title, detail)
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

    private fun ByteArray.toHexText(): String {
        // Annex-B 裸码流用起始码分割 NALU；页面直接展示十六进制，便于对照解析结果。
        return joinToString(separator = " ") { byte ->
            "%02X".format(byte.toInt() and 0xFF)
        }
    }

    private fun Int.dp(): Int = (this * resources.displayMetrics.density).toInt()
}
