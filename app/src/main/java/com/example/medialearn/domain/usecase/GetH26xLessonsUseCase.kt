package com.example.medialearn.domain.usecase

import com.example.medialearn.domain.model.H26xLesson
import com.example.medialearn.domain.repository.H26xLearningRepository

class GetH26xLessonsUseCase(
    private val repository: H26xLearningRepository
) {
    operator fun invoke(): List<H26xLesson> = repository.getLessons()
}

