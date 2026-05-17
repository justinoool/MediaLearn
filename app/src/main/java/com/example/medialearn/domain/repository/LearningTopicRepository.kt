package com.example.medialearn.domain.repository

import com.example.medialearn.domain.model.LearningTopic

interface LearningTopicRepository {
    fun getTopics(): List<LearningTopic>
}

