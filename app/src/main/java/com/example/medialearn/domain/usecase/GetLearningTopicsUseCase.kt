package com.example.medialearn.domain.usecase

import com.example.medialearn.domain.model.LearningTopic
import com.example.medialearn.domain.repository.LearningTopicRepository

class GetLearningTopicsUseCase(
    private val repository: LearningTopicRepository
) {
    operator fun invoke(): List<LearningTopic> = repository.getTopics()
}

