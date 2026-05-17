package com.example.medialearn.domain.usecase

import com.example.medialearn.domain.model.H26xCodec
import com.example.medialearn.domain.model.H26xNalUnit

class ParseH26xAnnexBNalUnitsUseCase {
    operator fun invoke(codec: H26xCodec, bytes: ByteArray): List<H26xNalUnit> {
        val startCodes = findStartCodes(bytes)
        if (startCodes.isEmpty()) return emptyList()

        return startCodes.mapIndexedNotNull { index, startCode ->
            val payloadStart = startCode.offset + startCode.size
            val payloadEnd = startCodes.getOrNull(index + 1)?.offset ?: bytes.size
            if (payloadStart >= payloadEnd) {
                return@mapIndexedNotNull null
            }

            val header = bytes[payloadStart].toInt() and 0xFF
            val nalType = when (codec) {
                // H.264 的 NAL header 低 5 位表示类型，例如 7 是 SPS，8 是 PPS，5 是 IDR。
                H26xCodec.AVC -> header and 0x1F
                // H.265 的 NAL header 使用 2 个字节，首字节 bit1-bit6 表示类型，因此要右移 1 位后取 6 位。
                H26xCodec.HEVC -> (header shr 1) and 0x3F
            }

            H26xNalUnit(
                index = index + 1,
                codec = codec,
                startCodeSize = startCode.size,
                payloadSize = payloadEnd - payloadStart,
                nalType = nalType,
                description = describeNalUnit(codec, nalType)
            )
        }
    }

    private fun findStartCodes(bytes: ByteArray): List<StartCode> {
        val startCodes = mutableListOf<StartCode>()
        var index = 0
        while (index <= bytes.size - 3) {
            val size = when {
                isStartCode(bytes, index, 4) -> 4
                isStartCode(bytes, index, 3) -> 3
                else -> 0
            }
            if (size > 0) {
                startCodes.add(StartCode(index, size))
                index += size
            } else {
                index++
            }
        }
        return startCodes
    }

    private fun isStartCode(bytes: ByteArray, index: Int, size: Int): Boolean {
        if (index + size > bytes.size) return false
        return if (size == 4) {
            bytes[index] == 0.toByte() &&
                bytes[index + 1] == 0.toByte() &&
                bytes[index + 2] == 0.toByte() &&
                bytes[index + 3] == 1.toByte()
        } else {
            bytes[index] == 0.toByte() &&
                bytes[index + 1] == 0.toByte() &&
                bytes[index + 2] == 1.toByte()
        }
    }

    private fun describeNalUnit(codec: H26xCodec, type: Int): String = when (codec) {
        H26xCodec.AVC -> when (type) {
            1 -> "非 IDR 图像片：普通预测帧，通常依赖前后参考帧。"
            5 -> "IDR 图像片：关键帧，解码器可从这里重新开始解码。"
            6 -> "SEI：补充增强信息，常携带时间、HDR 或业务侧元数据。"
            7 -> "SPS：序列参数集，描述分辨率、Profile、Level 等全局解码参数。"
            8 -> "PPS：图像参数集，描述一组图像片共享的编码参数。"
            else -> "其他 H.264 NALU 类型。"
        }
        H26xCodec.HEVC -> when (type) {
            19, 20 -> "IDR 图像：H.265 关键帧，随机访问和重新同步的重要入口。"
            32 -> "VPS：视频参数集，H.265 新增，用于描述多层级视频参数。"
            33 -> "SPS：序列参数集，描述分辨率、Profile、Level 等全局解码参数。"
            34 -> "PPS：图像参数集，描述图像片共享的编码参数。"
            39, 40 -> "SEI：补充增强信息，常用于携带显示或业务元数据。"
            else -> "其他 H.265 NALU 类型。"
        }
    }

    private data class StartCode(
        val offset: Int,
        val size: Int
    )
}

