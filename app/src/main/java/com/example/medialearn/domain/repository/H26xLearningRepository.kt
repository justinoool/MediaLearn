package com.example.medialearn.domain.repository

import com.example.medialearn.domain.model.H26xLesson
import com.example.medialearn.domain.model.H26xSampleStream

interface H26xLearningRepository {
    fun getLessons(): List<H26xLesson>
    fun getSampleStreams(): List<H26xSampleStream>
}

