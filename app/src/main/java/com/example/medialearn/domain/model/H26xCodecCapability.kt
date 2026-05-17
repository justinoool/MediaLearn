package com.example.medialearn.domain.model

data class H26xCodecCapability(
    val codec: H26xCodec,
    val canEncode: Boolean,
    val canDecode: Boolean
)

