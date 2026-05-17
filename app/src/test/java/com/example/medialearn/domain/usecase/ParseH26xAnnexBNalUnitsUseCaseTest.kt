package com.example.medialearn.domain.usecase

import com.example.medialearn.data.H26xLearningRepositoryImpl
import com.example.medialearn.domain.model.H26xCodec
import org.junit.Assert.assertEquals
import org.junit.Test

class ParseH26xAnnexBNalUnitsUseCaseTest {
    private val parser = ParseH26xAnnexBNalUnitsUseCase()

    @Test
    fun invoke_parsesH264AnnexBStartCodesAndNalTypes() {
        val sample = H26xLearningRepositoryImpl()
            .getSampleStreams()
            .first { it.codec == H26xCodec.AVC }

        val nalUnits = parser(sample.codec, sample.bytes)

        assertEquals(listOf(7, 8, 5), nalUnits.map { it.nalType })
        assertEquals(listOf(4, 4, 3), nalUnits.map { it.startCodeSize })
    }

    @Test
    fun invoke_parsesH265AnnexBStartCodesAndNalTypes() {
        val sample = H26xLearningRepositoryImpl()
            .getSampleStreams()
            .first { it.codec == H26xCodec.HEVC }

        val nalUnits = parser(sample.codec, sample.bytes)

        assertEquals(listOf(32, 33, 34, 19), nalUnits.map { it.nalType })
        assertEquals(listOf(4, 4, 3, 3), nalUnits.map { it.startCodeSize })
    }
}

