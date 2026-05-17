package com.example.medialearn.domain.usecase

import com.example.medialearn.data.LearningTopicRepositoryImpl
import com.example.medialearn.domain.model.LearningTopicId
import com.example.medialearn.domain.model.LearningTopicStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GetLearningTopicsUseCaseTest {
    @Test
    fun invoke_returnsMediaCodecVideoDecodeAsNextTopicAndCleanPlayerAsPlannedTopic() {
        val topics = GetLearningTopicsUseCase(LearningTopicRepositoryImpl())()

        assertTrue(topics.any { it.id == LearningTopicId.CAMERA_X })
        assertEquals(
            LearningTopicStatus.READY,
            topics.first { it.id == LearningTopicId.MEDIA_CONTAINER_EXTRACTOR }.status
        )
        assertEquals(
            LearningTopicStatus.NEXT,
            topics.first { it.id == LearningTopicId.MEDIA_CODEC_VIDEO_DECODE }.status
        )
        assertEquals(
            LearningTopicStatus.PLANNED,
            topics.first { it.id == LearningTopicId.CLEAN_PLAYER_ARCHITECTURE }.status
        )
    }
}
