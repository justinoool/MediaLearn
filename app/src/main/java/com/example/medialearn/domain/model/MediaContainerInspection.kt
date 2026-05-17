package com.example.medialearn.domain.model

data class MediaContainerInspection(
    val displayName: String,
    val tracks: List<MediaTrackInfo>,
    val videoSamples: List<MediaSampleInfo>
)

data class MediaTrackInfo(
    val index: Int,
    val type: MediaTrackType,
    val mimeType: String,
    val durationUs: Long?,
    val width: Int? = null,
    val height: Int? = null,
    val sampleRate: Int? = null,
    val channelCount: Int? = null
)

enum class MediaTrackType {
    VIDEO,
    AUDIO,
    OTHER
}

data class MediaSampleInfo(
    val index: Int,
    val sizeBytes: Int,
    val presentationTimeUs: Long,
    val flags: Int
)
