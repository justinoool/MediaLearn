package com.example.medialearn.presentation.h26x

import android.media.MediaCodecInfo
import android.media.MediaCodecList
import com.example.medialearn.domain.model.H26xCodec
import com.example.medialearn.domain.model.H26xCodecCapability

class H26xCodecCapabilityReader {
    fun read(): List<H26xCodecCapability> {
        // MediaCodecList 代表当前设备真实暴露的编解码器能力；H.265 支持尤其依赖芯片和系统实现。
        val codecInfos = MediaCodecList(MediaCodecList.ALL_CODECS).codecInfos
        return H26xCodec.entries.map { codec ->
            H26xCodecCapability(
                codec = codec,
                canEncode = codecInfos.hasCodec(codec, encoder = true),
                canDecode = codecInfos.hasCodec(codec, encoder = false)
            )
        }
    }

    private fun Array<MediaCodecInfo>.hasCodec(codec: H26xCodec, encoder: Boolean): Boolean =
        any { info ->
            info.isEncoder == encoder && info.supportedTypes.any { type ->
                type.equals(codec.mimeType, ignoreCase = true)
            }
        }
}
