package com.example.medialearn.data

import com.example.medialearn.domain.model.LearningTopic
import com.example.medialearn.domain.model.LearningTopicId
import com.example.medialearn.domain.model.LearningTopicStatus
import com.example.medialearn.domain.repository.LearningTopicRepository

class LearningTopicRepositoryImpl : LearningTopicRepository {
    override fun getTopics(): List<LearningTopic> = listOf(
        LearningTopic(
            id = LearningTopicId.MEDIA_RECORDER_PLAYER,
            title = "MediaRecorder / MediaPlayer",
            summary = "从系统高层 API 理解录音、封装文件和基础播放。",
            status = LearningTopicStatus.READY
        ),
        LearningTopic(
            id = LearningTopicId.AUDIO_RECORD_PCM,
            title = "AudioRecord 与 PCM / WAV",
            summary = "学习低层 PCM 采集、采样参数和 WAV 文件写入。",
            status = LearningTopicStatus.READY
        ),
        LearningTopic(
            id = LearningTopicId.VIDEO_VIEW,
            title = "VideoView 本地视频播放",
            summary = "理解本地 URI、进度控制、横竖屏和播放器生命周期。",
            status = LearningTopicStatus.READY
        ),
        LearningTopic(
            id = LearningTopicId.CAMERA_X,
            title = "CameraX 预览、拍照与分析",
            summary = "把相机预览、拍照和 YUV 图像分析作为独立知识点学习。",
            status = LearningTopicStatus.READY
        ),
        LearningTopic(
            id = LearningTopicId.YUV_H265,
            title = "H.264 / H.265 码流基础",
            summary = "学习编码格式、NALU、参数集和 Android MediaCodec 能力检测。",
            status = LearningTopicStatus.READY
        ),
        LearningTopic(
            id = LearningTopicId.MEDIA_CONTAINER_EXTRACTOR,
            title = "MediaExtractor 容器与轨道",
            summary = "用系统解封装 API 读取本地媒体文件，观察视频轨、音频轨和 sample 时间戳。",
            status = LearningTopicStatus.READY
        ),
        LearningTopic(
            id = LearningTopicId.MEDIA_CODEC_VIDEO_DECODE,
            title = "MediaCodec 视频解码",
            summary = "把视频轨 sample 喂给系统解码器，并渲染到 SurfaceView。",
            status = LearningTopicStatus.NEXT
        ),
        LearningTopic(
            id = LearningTopicId.CLEAN_PLAYER_ARCHITECTURE,
            title = "Clean Architecture 播放器",
            summary = "下一阶段定义播放源、播放状态和统一播放器接口。",
            status = LearningTopicStatus.PLANNED
        )
    )
}
