package com.example.medialearn.domain.model

data class LearningTopic(
    val id: LearningTopicId,
    val title: String,
    val summary: String,
    val status: LearningTopicStatus
)

