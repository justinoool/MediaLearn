package com.example.medialearn.domain.usecase

import com.example.medialearn.domain.model.MediaContainerInspection
import com.example.medialearn.domain.model.MediaContainerReportBlock
import com.example.medialearn.domain.model.MediaTrackInfo
import com.example.medialearn.domain.model.MediaTrackType

class BuildMediaContainerReportUseCase {
    operator fun invoke(inspection: MediaContainerInspection): List<MediaContainerReportBlock> {
        val overview = MediaContainerReportBlock(
            title = "容器文件：${inspection.displayName}",
            detail = "MP4、MKV、FLV 这类文件更像快递箱；真正的视频编码可能是 H.264/H.265，音频编码可能是 AAC/MP3。这里先把箱子里的轨道拆开看。"
        )
        return listOf(overview) + inspection.tracks.map(::trackBlock) + sampleBlock(inspection)
    }

    private fun trackBlock(track: MediaTrackInfo): MediaContainerReportBlock {
        return MediaContainerReportBlock(
            title = "轨道 ${track.index}：${track.type.label()}",
            detail = buildString {
                append("MIME：")
                append(track.mimeType)
                append("\n时长：")
                append(track.durationUs.asDurationText())
                append(track.videoDetail())
                append(track.audioDetail())
            }
        )
    }

    private fun sampleBlock(inspection: MediaContainerInspection): MediaContainerReportBlock {
        val detail = if (inspection.videoSamples.isEmpty()) {
            "没有找到视频 sample。sample 可以理解成播放器每次喂给解码器的一小包压缩数据。"
        } else {
            // PTS 是后续学习音视频同步的核心：画面什么时候显示，不能只看读取顺序。
            inspection.videoSamples.joinToString(separator = "\n") { sample ->
                "sample ${sample.index}：${sample.sizeBytes} 字节，PTS=${sample.presentationTimeUs.asMsText()}，flags=${sample.flags}"
            } + "\nPTS 表示这一包视频数据应该在什么时候显示，后面做音视频同步会用到。"
        }
        return MediaContainerReportBlock(
            title = "前几包视频 sample",
            detail = detail
        )
    }

    private fun MediaTrackInfo.videoDetail(): String {
        if (type != MediaTrackType.VIDEO) return ""
        val sizeText = if (width != null && height != null) "${width}x${height}" else "未知"
        return "\n宽高：$sizeText"
    }

    private fun MediaTrackInfo.audioDetail(): String {
        if (type != MediaTrackType.AUDIO) return ""
        val sampleRateText = sampleRate?.let { "$it Hz" } ?: "未知"
        val channelText = channelCount?.let { "$it 声道" } ?: "未知"
        return "\n采样率：$sampleRateText\n声道：$channelText"
    }

    private fun MediaTrackType.label(): String = when (this) {
        MediaTrackType.VIDEO -> "视频"
        MediaTrackType.AUDIO -> "音频"
        MediaTrackType.OTHER -> "其他"
    }

    private fun Long?.asDurationText(): String {
        if (this == null || this < 0L) return "未知"
        return "${this / 1_000_000}.${((this % 1_000_000) / 10_000).toString().padStart(2, '0')} 秒"
    }

    private fun Long.asMsText(): String = "${this / 1000} ms"
}
