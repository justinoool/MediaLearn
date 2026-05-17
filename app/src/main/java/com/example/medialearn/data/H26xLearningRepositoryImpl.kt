package com.example.medialearn.data

import com.example.medialearn.domain.model.H26xCodec
import com.example.medialearn.domain.model.H26xLesson
import com.example.medialearn.domain.model.H26xSampleStream
import com.example.medialearn.domain.repository.H26xLearningRepository

class H26xLearningRepositoryImpl : H26xLearningRepository {
    override fun getLessons(): List<H26xLesson> = listOf(
        // 知识点 1：先区分“编码格式”和“容器格式”，否则看到 .mp4 很容易误以为它等同于 H.264。
        H26xLesson(
            title = "编码格式不是文件格式",
            detail = "H.264/H.265 描述的是视频帧如何压缩成码流；MP4、MKV 这类容器负责把视频、音频、时间戳和元数据组织成文件。"
        ),
        // 知识点 2：H.265 的核心价值是码率效率，但代价是算力、功耗和兼容性，需要在工程中权衡。
        H26xLesson(
            title = "H.265 的目标是更高压缩率",
            detail = "同等主观画质下，H.265 通常比 H.264 更省码率，但编码计算量更高，老设备兼容性也弱一些。"
        ),
        // 知识点 3：NALU 是裸码流的结构单元，后续学习 MediaCodec 输入输出都要围绕它理解。
        H26xLesson(
            title = "NALU 是学习码流的最小入口",
            detail = "裸 H.264/H.265 Annex-B 码流用 00 00 01 或 00 00 00 01 分隔 NALU；解码器依靠 SPS/PPS/VPS 等参数集理解后续图像数据。"
        ),
        // 知识点 4：Android 不保证每台设备都有同样的编码器，必须运行时检查真实 Codec 能力。
        H26xLesson(
            title = "Android 通过 MediaCodec 接入硬件能力",
            detail = "MediaCodec 使用 video/avc 表示 H.264，video/hevc 表示 H.265；具体是否能编码或解码取决于当前设备的 Codec 列表。"
        )
    )

    override fun getSampleStreams(): List<H26xSampleStream> = listOf(
        H26xSampleStream(
            codec = H26xCodec.AVC,
            bytes = byteArrayOf(
                0x00, 0x00, 0x00, 0x01, 0x67, 0x42, 0x00, 0x1E,
                0x00, 0x00, 0x00, 0x01, 0x68, 0xCE.toByte(), 0x06, 0xE2.toByte(),
                0x00, 0x00, 0x01, 0x65, 0x88.toByte(), 0x84.toByte()
            )
        ),
        H26xSampleStream(
            codec = H26xCodec.HEVC,
            bytes = byteArrayOf(
                0x00, 0x00, 0x00, 0x01, 0x40, 0x01, 0x0C, 0x01,
                0x00, 0x00, 0x00, 0x01, 0x42, 0x01, 0x01, 0x60,
                0x00, 0x00, 0x01, 0x44, 0x01, 0xC0.toByte(),
                0x00, 0x00, 0x01, 0x26, 0x01, 0xAF.toByte()
            )
        )
    )
}
