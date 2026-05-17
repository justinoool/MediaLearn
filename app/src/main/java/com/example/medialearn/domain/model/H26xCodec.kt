package com.example.medialearn.domain.model

enum class H26xCodec(
    val displayName: String,
    val mimeType: String
) {
    AVC("H.264 / AVC", "video/avc"),
    HEVC("H.265 / HEVC", "video/hevc")
}

