package com.example.medialearn.presentation.home

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.example.medialearn.AudioRecordActivity
import com.example.medialearn.CameraXActivity
import com.example.medialearn.MediaExtractorActivity
import com.example.medialearn.MediaActivity
import com.example.medialearn.MediaCodecVideoDecodeActivity
import com.example.medialearn.VideoActivity
import com.example.medialearn.domain.model.LearningTopicId
import com.example.medialearn.h265Activity

class LearningTopicNavigator(private val context: Context) {
    fun open(topicId: LearningTopicId) {
        val activityClass = activityClassFor(topicId)
        if (activityClass == null) {
            Toast.makeText(context, "该知识点将在下一阶段实现", Toast.LENGTH_SHORT).show()
            return
        }
        context.startActivity(Intent(context, activityClass))
    }

    private fun activityClassFor(topicId: LearningTopicId): Class<out Activity>? = when (topicId) {
        LearningTopicId.MEDIA_RECORDER_PLAYER -> MediaActivity::class.java
        LearningTopicId.AUDIO_RECORD_PCM -> AudioRecordActivity::class.java
        LearningTopicId.VIDEO_VIEW -> VideoActivity::class.java
        LearningTopicId.CAMERA_X -> CameraXActivity::class.java
        LearningTopicId.YUV_H265 -> h265Activity::class.java
        LearningTopicId.MEDIA_CONTAINER_EXTRACTOR -> MediaExtractorActivity::class.java
        LearningTopicId.MEDIA_CODEC_VIDEO_DECODE -> MediaCodecVideoDecodeActivity::class.java
        LearningTopicId.CLEAN_PLAYER_ARCHITECTURE -> null
    }
}
