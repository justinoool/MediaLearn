package com.example.medialearn.data.media

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.Surface

class AndroidVideoSurfaceDecoder(
    private val context: Context,
    private val listener: Listener
) {
    interface Listener {
        fun onStatusChanged(message: String)
        fun onError(message: String, error: Throwable? = null)
        fun onCompleted()
    }

    @Volatile
    private var stopRequested = false
    private var decodeThread: Thread? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    fun play(uri: Uri, surface: Surface) {
        stop()
        stopRequested = false
        decodeThread = Thread {
            decode(uri, surface)
        }.apply {
            name = "MediaCodecVideoDecode"
            start()
        }
    }

    fun stop() {
        stopRequested = true
        val thread = decodeThread ?: return
        thread.interrupt()
        thread.join(STOP_JOIN_TIMEOUT_MS)
        decodeThread = null
    }

    private fun decode(uri: Uri, surface: Surface) {
        var extractor: MediaExtractor? = null
        var codec: MediaCodec? = null
        try {
            postStatus("正在打开媒体文件")
            extractor = MediaExtractor().apply {
                // MediaExtractor 继续负责“拆箱”：它从 MP4 里一包一包取出压缩后的视频数据。
                setDataSource(context, uri, null)
            }
            val videoTrack = extractor.findVideoTrack()
                ?: throw IllegalArgumentException("没有找到视频轨")
            extractor.selectTrack(videoTrack.index)

            postStatus("找到视频轨：${videoTrack.mimeType}，准备解码")
            codec = MediaCodec.createDecoderByType(videoTrack.mimeType).apply {
                // Surface 是解码器的画布。配置后，解码出来的画面会直接交给 SurfaceView 显示。
                configure(videoTrack.format, surface, null, 0)
                start()
            }

            runDecodeLoop(extractor, codec)
            if (!stopRequested) {
                postCompleted()
            }
        } catch (error: Throwable) {
            if (!stopRequested) {
                postError("视频解码失败：${error.message ?: "未知错误"}", error)
            }
        } finally {
            releaseCodec(codec)
            extractor?.release()
        }
    }

    private fun runDecodeLoop(
        extractor: MediaExtractor,
        codec: MediaCodec
    ) {
        val bufferInfo = MediaCodec.BufferInfo()
        var inputEnded = false
        var outputEnded = false
        var playbackStartMs = UNSET_TIME_MS
        var renderedFrameCount = 0

        postStatus("开始解码：压缩 sample -> MediaCodec -> SurfaceView")
        while (!stopRequested && !outputEnded) {
            if (!inputEnded) {
                inputEnded = queueNextInputSample(extractor, codec)
            }

            val outputIndex = codec.dequeueOutputBuffer(bufferInfo, DEQUEUE_TIMEOUT_US)
            when {
                outputIndex >= 0 -> {
                    val shouldRender = bufferInfo.size > 0
                    if (shouldRender) {
                        playbackStartMs = waitUntilPresentationTime(bufferInfo.presentationTimeUs, playbackStartMs)
                    }
                    // 第二个参数传 true 时，MediaCodec 会把这一帧画到 configure 时绑定的 Surface 上。
                    codec.releaseOutputBuffer(outputIndex, shouldRender)
                    if (shouldRender) {
                        renderedFrameCount += 1
                        if (renderedFrameCount == 1) {
                            postStatus("第一帧已提交给 SurfaceView，后续帧正在按 PTS 渲染")
                        }
                    }
                    outputEnded = bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                }
                outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    postStatus("输出格式已确定：${codec.outputFormat}")
                }
            }
        }
    }

    private fun queueNextInputSample(
        extractor: MediaExtractor,
        codec: MediaCodec
    ): Boolean {
        val inputIndex = codec.dequeueInputBuffer(DEQUEUE_TIMEOUT_US)
        if (inputIndex < 0) return false

        val inputBuffer = codec.getInputBuffer(inputIndex)
            ?: throw IllegalStateException("无法获取解码器输入缓冲区")
        inputBuffer.clear()
        // 这里拿到的仍然是 H.264/H.265 这类压缩数据，还不是能直接显示的图像。
        val sampleSize = extractor.readSampleData(inputBuffer, 0)
        if (sampleSize < 0) {
            codec.queueInputBuffer(
                inputIndex,
                0,
                0,
                0,
                MediaCodec.BUFFER_FLAG_END_OF_STREAM
            )
            return true
        }

        val presentationTimeUs = extractor.sampleTime
        codec.queueInputBuffer(
            inputIndex,
            0,
            sampleSize,
            presentationTimeUs,
            extractor.sampleFlags
        )
        // advance 就是告诉拆箱器：“这一包已经喂给解码器了，请给我下一包。”
        extractor.advance()
        return false
    }

    private fun waitUntilPresentationTime(
        presentationTimeUs: Long,
        currentStartMs: Long
    ): Long {
        val startMs = if (currentStartMs == UNSET_TIME_MS) {
            System.currentTimeMillis() - presentationTimeUs / 1000
        } else {
            currentStartMs
        }
        // PTS 决定这一帧该什么时候显示。这里做最小版同步：早到的帧等一等，避免视频一口气跑完。
        val targetMs = startMs + presentationTimeUs / 1000
        while (!stopRequested) {
            val delayMs = targetMs - System.currentTimeMillis()
            if (delayMs <= 0) break
            Thread.sleep(delayMs.coerceAtMost(MAX_FRAME_SLEEP_MS))
        }
        return startMs
    }

    private fun MediaExtractor.findVideoTrack(): VideoTrack? {
        for (index in 0 until trackCount) {
            val format = getTrackFormat(index)
            val mimeType = format.getString(MediaFormat.KEY_MIME) ?: continue
            if (mimeType.startsWith("video/")) {
                return VideoTrack(index, mimeType, format)
            }
        }
        return null
    }

    private fun releaseCodec(codec: MediaCodec?) {
        if (codec == null) return
        try {
            codec.stop()
        } catch (_: IllegalStateException) {
            // stop 只在成功 start 后才合法；失败路径里忽略它，下面 release 才是必须做的清理。
        } finally {
            codec.release()
        }
    }

    private fun postStatus(message: String) {
        mainHandler.post { listener.onStatusChanged(message) }
    }

    private fun postError(message: String, error: Throwable?) {
        mainHandler.post { listener.onError(message, error) }
    }

    private fun postCompleted() {
        mainHandler.post { listener.onCompleted() }
    }

    private data class VideoTrack(
        val index: Int,
        val mimeType: String,
        val format: MediaFormat
    )

    private companion object {
        const val DEQUEUE_TIMEOUT_US = 10_000L
        const val MAX_FRAME_SLEEP_MS = 20L
        const val STOP_JOIN_TIMEOUT_MS = 300L
        const val UNSET_TIME_MS = Long.MIN_VALUE
    }
}
