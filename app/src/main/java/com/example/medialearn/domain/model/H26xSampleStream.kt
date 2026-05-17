package com.example.medialearn.domain.model

data class H26xSampleStream(
    val codec: H26xCodec,
    val bytes: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is H26xSampleStream) return false
        return codec == other.codec && bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int = 31 * codec.hashCode() + bytes.contentHashCode()
}

