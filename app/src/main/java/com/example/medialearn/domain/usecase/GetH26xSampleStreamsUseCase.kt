package com.example.medialearn.domain.usecase

import com.example.medialearn.domain.model.H26xSampleStream
import com.example.medialearn.domain.repository.H26xLearningRepository

class GetH26xSampleStreamsUseCase(
    private val repository: H26xLearningRepository
) {
    operator fun invoke(): List<H26xSampleStream> = repository.getSampleStreams()
}

