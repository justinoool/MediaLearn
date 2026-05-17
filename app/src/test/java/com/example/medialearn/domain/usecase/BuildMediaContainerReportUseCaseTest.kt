package com.example.medialearn.domain.usecase

import com.example.medialearn.domain.model.MediaContainerInspection
import com.example.medialearn.domain.model.MediaSampleInfo
import com.example.medialearn.domain.model.MediaTrackInfo
import com.example.medialearn.domain.model.MediaTrackType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildMediaContainerReportUseCaseTest {
    private val useCase = BuildMediaContainerReportUseCase()

    @Test
    fun invoke_buildsReadableBlocksForVideoAndAudioTracks() {
        val report = useCase(
            MediaContainerInspection(
                displayName = "lesson.mp4",
                tracks = listOf(
                    MediaTrackInfo(
                        index = 0,
                        type = MediaTrackType.VIDEO,
                        mimeType = "video/avc",
                        durationUs = 3_500_000,
                        width = 1920,
                        height = 1080
                    ),
                    MediaTrackInfo(
                        index = 1,
                        type = MediaTrackType.AUDIO,
                        mimeType = "audio/mp4a-latm",
                        durationUs = 3_500_000,
                        sampleRate = 44100,
                        channelCount = 2
                    )
                ),
                videoSamples = listOf(
                    MediaSampleInfo(index = 0, sizeBytes = 128, presentationTimeUs = 0, flags = 1),
                    MediaSampleInfo(index = 1, sizeBytes = 96, presentationTimeUs = 33_333, flags = 0)
                )
            )
        )

        assertEquals("容器文件：lesson.mp4", report.first().title)
        assertTrue(report.any { it.detail.contains("video/avc") && it.detail.contains("1920x1080") })
        assertTrue(report.any { it.detail.contains("audio/mp4a-latm") && it.detail.contains("44100 Hz") })
        assertTrue(report.last().detail.contains("PTS=33 ms"))
    }
}
