package com.example.medialearn

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.medialearn.R
import java.util.concurrent.atomic.AtomicBoolean

class PcmActivity : AppCompatActivity() {

    companion object {
        // 常量定义
        private const val PERMISSION_REQUEST_CODE = 200
        private const val SAMPLE_RATE = 44100            // 采样率
        private const val CHANNEL_CONFIG_IN = AudioFormat.CHANNEL_IN_MONO     // 输入声道配置（单声道）
        private const val CHANNEL_CONFIG_OUT = AudioFormat.CHANNEL_OUT_MONO   // 输出声道配置
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT       // 音频编码格式
        private val BUFFER_SIZE = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            CHANNEL_CONFIG_IN,
            AUDIO_FORMAT
        )
    }

    // 音频相关变量
    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    private var recordingThread: Thread? = null

    // 状态控制原子变量
    private val isRecording = AtomicBoolean(false)
    private val isPlaying = AtomicBoolean(false)

    // UI 组件
    private lateinit var startDirectButton: Button
    private lateinit var stopDirectButton: Button
    private lateinit var statusTextView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pcm)

        // 初始化UI组件
        startDirectButton = findViewById(R.id.startDirectButton)
        stopDirectButton = findViewById(R.id.stopDirectButton)
        statusTextView = findViewById(R.id.statusTextView)

        // 初始按钮状态
        stopDirectButton.isEnabled = false

        // 检查权限
        checkPermission()

        // 开始直接播放按钮点击事件
        startDirectButton.setOnClickListener {
            startDirectPlayback()
            startDirectButton.isEnabled = false
            stopDirectButton.isEnabled = true
            statusTextView.text = "状态: 直接音频传输中..."
        }

        // 停止直接播放按钮点击事件
        stopDirectButton.setOnClickListener {
            stopDirectPlayback()
            startDirectButton.isEnabled = true
            stopDirectButton.isEnabled = false
            statusTextView.text = "状态: 已停止"
        }
    }

    // 权限检查方法
    private fun checkPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                PERMISSION_REQUEST_CODE
            )
        }
    }

    // 开始直接音频传输方法
    @SuppressLint("MissingPermission")
    private fun startDirectPlayback() {
        // 创建 AudioRecord 实例
        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,     // 音频源：麦克风
            SAMPLE_RATE,                       // 采样率
            CHANNEL_CONFIG_IN,                 // 输入声道配置
            AUDIO_FORMAT,                      // 音频格式
            BUFFER_SIZE * 2                    // 缓冲区大小（扩大2倍）
        )

        // 创建 AudioTrack 实例
        audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)// 指定音频用于媒体播放
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH) //表明音频内容是语音/语音内容
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AUDIO_FORMAT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(CHANNEL_CONFIG_OUT)
                    .build()
            )
            .setBufferSizeInBytes(BUFFER_SIZE * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        // 检查音频设备是否初始化成功
        if (audioRecord?.state == AudioRecord.STATE_INITIALIZED &&
            audioTrack?.state == AudioTrack.STATE_INITIALIZED) {

            // 设置状态标志
            isRecording.set(true)
            isPlaying.set(true)

            // 启动录音和播放
            audioRecord?.startRecording()
            audioTrack?.play()

            // 创建音频传输线程
            recordingThread = Thread {
                // 音频缓冲区
                val buffer = ByteArray(BUFFER_SIZE)

                // 持续读取麦克风数据并播放
                while (isRecording.get() && isPlaying.get()) {
                    // 从麦克风读取音频数据
                    val readBytes = audioRecord?.read(buffer, 0, BUFFER_SIZE) ?: 0

                    // 如果成功读取数据，则写入AudioTrack进行播放
                    if (readBytes > 0 && isPlaying.get()) {
                        audioTrack?.write(buffer, 0, readBytes)
                    }
                }
            }
            recordingThread?.start()

            Toast.makeText(this, "直接PCM音频传输开始", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "音频设备初始化失败", Toast.LENGTH_SHORT).show()
        }
    }

    // 停止直接音频传输方法
    private fun stopDirectPlayback() {
        // 停止录音和播放
        isRecording.set(false)
        isPlaying.set(false)

        // 停止并释放 AudioRecord
        audioRecord?.let {
            if (it.state == AudioRecord.STATE_INITIALIZED) {
                it.stop()
                it.release()
            }
        }
        audioRecord = null

        // 停止并释放 AudioTrack
        audioTrack?.let {
            it.stop()
            it.release()
        }
        audioTrack = null

        // 等待录音线程结束
        recordingThread?.join()
        recordingThread = null

        Toast.makeText(this, "直接PCM音频传输已停止", Toast.LENGTH_SHORT).show()
    }

    // 活动销毁时释放资源
    override fun onDestroy() {
        super.onDestroy()

        // 确保释放资源
        audioRecord?.release()
        audioTrack?.release()
    }
}