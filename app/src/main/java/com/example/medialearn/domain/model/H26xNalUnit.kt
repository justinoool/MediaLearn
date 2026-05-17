package com.example.medialearn.domain.model

data class H26xNalUnit(
    val index: Int,
    val codec: H26xCodec,
    val startCodeSize: Int,
    val payloadSize: Int,
    val nalType: Int,
    val description: String
)

