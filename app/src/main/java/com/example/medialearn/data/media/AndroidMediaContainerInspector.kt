package com.example.medialearn.data.media

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.provider.OpenableColumns
import com.example.medialearn.domain.model.MediaContainerInspection
import com.example.medialearn.domain.model.MediaSampleInfo
import com.example.medialearn.domain.model.MediaTrackInfo
import com.example.medialearn.domain.model.MediaTrackType
import java.nio.ByteBuffer

/**
 * 这个类只负责“拆箱看内容”，不负责播放和解码。
 *
 * 大白话理解：
 * MP4/MKV 这类文件像快递箱，里面可能装着视频轨、音频轨、字幕轨等。
 * MediaExtractor 就是 Android 系统提供的拆箱工具，用来问清楚：
 * 1. 箱子里有几条轨道。
 * 2. 每条轨道是什么编码格式。
 * 3. 视频轨前几包压缩数据的大小和显示时间。
 */
class AndroidMediaContainerInspector(private val context: Context) {
    fun inspect(uri: Uri): MediaContainerInspection {
        val extractor = MediaExtractor()
        return try {
            // 这里把 SAF 选择出来的 Uri 交给 MediaExtractor；它会自己识别容器格式并准备读取轨道。
            extractor.setDataSource(context, uri, null)
            val tracks = readTracks(extractor)
            val videoTrackIndex = tracks.firstOrNull { it.type == MediaTrackType.VIDEO }?.index
            val samples = if (videoTrackIndex == null) {
                emptyList()
            } else {
                // 当前阶段只观察视频 sample，不做 MediaCodec 解码，避免一次学太多概念。
                readVideoSamples(extractor, videoTrackIndex)
            }
            MediaContainerInspection(
                displayName = uri.displayName(),
                tracks = tracks,
                videoSamples = samples
            )
        } finally {
            // MediaExtractor 持有底层文件和解析资源，用完必须释放，否则页面退出后仍可能占着文件句柄。
            extractor.release()
        }
    }

    private fun readTracks(extractor: MediaExtractor): List<MediaTrackInfo> {
        return (0 until extractor.trackCount).map { index ->
            // track format 是轨道身份证：MIME、宽高、采样率、声道数等关键信息都在里面。
            val format = extractor.getTrackFormat(index)
            format.toTrackInfo(index)
        }
    }

    private fun readVideoSamples(
        extractor: MediaExtractor,
        trackIndex: Int
    ): List<MediaSampleInfo> {
        // 必须先选中轨道，MediaExtractor 才知道接下来 readSampleData 要从哪条轨道取数据。
        extractor.selectTrack(trackIndex)
        val sampleBuffer = ByteBuffer.allocate(SAMPLE_BUFFER_SIZE)
        val samples = mutableListOf<MediaSampleInfo>()
        while (samples.size < MAX_SAMPLE_COUNT) {
            sampleBuffer.clear()
            // sample 可以理解成“容器拆出来的一小包压缩数据”，后续会把它喂给 MediaCodec 解码。
            val sampleSize = extractor.readSampleData(sampleBuffer, 0)
            if (sampleSize < 0) break
            samples += MediaSampleInfo(
                index = samples.size,
                sizeBytes = sampleSize,
                presentationTimeUs = extractor.sampleTime,
                flags = extractor.sampleFlags
            )
            // advance 像“翻到下一包数据”，不调用它会一直停在当前 sample。
            extractor.advance()
        }
        // 当前只是短暂观察轨道，读完后取消选中，保持资源状态清楚。
        extractor.unselectTrack(trackIndex)
        return samples
    }

    private fun MediaFormat.toTrackInfo(index: Int): MediaTrackInfo {
        val mimeType = getOptionalString(MediaFormat.KEY_MIME) ?: "unknown"
        return MediaTrackInfo(
            index = index,
            type = mimeType.toTrackType(),
            mimeType = mimeType,
            durationUs = getOptionalLong(MediaFormat.KEY_DURATION),
            width = getOptionalInt(MediaFormat.KEY_WIDTH),
            height = getOptionalInt(MediaFormat.KEY_HEIGHT),
            sampleRate = getOptionalInt(MediaFormat.KEY_SAMPLE_RATE),
            channelCount = getOptionalInt(MediaFormat.KEY_CHANNEL_COUNT)
        )
    }

    private fun String.toTrackType(): MediaTrackType = when {
        startsWith("video/") -> MediaTrackType.VIDEO
        startsWith("audio/") -> MediaTrackType.AUDIO
        else -> MediaTrackType.OTHER
    }

    private fun MediaFormat.getOptionalString(key: String): String? {
        return if (containsKey(key)) getString(key) else null
    }

    private fun MediaFormat.getOptionalLong(key: String): Long? {
        return if (containsKey(key)) getLong(key) else null
    }

    private fun MediaFormat.getOptionalInt(key: String): Int? {
        return if (containsKey(key)) getInteger(key) else null
    }

    private fun Uri.displayName(): String {
        // SAF 返回的 Uri 不一定有普通文件路径，所以优先从 ContentResolver 查询用户能看懂的文件名。
        context.contentResolver.query(this, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex >= 0 && cursor.moveToFirst()) {
                return cursor.getString(nameIndex)
            }
        }
        return lastPathSegment ?: "未知文件"
    }

    private companion object {
        // 学习页只看前几包就够了；读太多会让页面信息变杂，也会误导成“这里在播放视频”。
        const val MAX_SAMPLE_COUNT = 8

        // 这里只是临时接住一包压缩数据，不把数据保存起来；1MB 足够覆盖大多数学习样例的单个 sample。
        const val SAMPLE_BUFFER_SIZE = 1024 * 1024
    }
}
