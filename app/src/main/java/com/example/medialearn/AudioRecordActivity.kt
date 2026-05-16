package com.example.medialearn

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.medialearn.R
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException

class AudioRecordActivity : AppCompatActivity() {
    companion object {
        private const val PERMISSION_REQUEST_CODE = 200
        private const val SAMPLE_RATE = 44100  // 采样率
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO  // 单声道录音
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT  // 16位PCM编码
        private val BUFFER_SIZE = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            CHANNEL_CONFIG,
            AUDIO_FORMAT
        )  // 最小缓冲区大小
    }

    private var audioRecord: AudioRecord? = null
    private var isRecording = false
    private var recordingThread: Thread? = null
    private lateinit var wavFile: File

    private lateinit var startRecordButton: Button
    private lateinit var stopRecordButton: Button
    private lateinit var playWavButton: Button
    private lateinit var statusTextView: TextView
    private lateinit var recordingProgressBar: ProgressBar
    private lateinit var fileInfoTextView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_audio_record)

        // 初始化UI组件
        startRecordButton = findViewById(R.id.startRecordButton)
        stopRecordButton = findViewById(R.id.stopRecordButton)
        playWavButton = findViewById(R.id.playWavButton)
        statusTextView = findViewById(R.id.statusTextView)
        recordingProgressBar = findViewById(R.id.recordingProgressBar)
        fileInfoTextView = findViewById(R.id.fileInfoTextView)

        // 初始按钮状态
        stopRecordButton.isEnabled = false
        playWavButton.isEnabled = false

        // 检查权限
        checkPermission()

        // 为按钮设置点击监听器
        startRecordButton.setOnClickListener {
            startRecording()
            startRecordButton.isEnabled = false
            stopRecordButton.isEnabled = true
            playWavButton.isEnabled = false
            statusTextView.text = "状态: 录音中..."
            recordingProgressBar.visibility = View.VISIBLE
        }

        stopRecordButton.setOnClickListener {
            stopRecording()
            startRecordButton.isEnabled = true
            stopRecordButton.isEnabled = false
            playWavButton.isEnabled = true
            statusTextView.text = "状态: 录音已完成"
            recordingProgressBar.visibility = View.INVISIBLE
        }

        playWavButton.setOnClickListener {
            playWavFile()
            statusTextView.text = "状态: 正在播放WAV文件"
        }
    }

    private fun checkPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) != PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.WRITE_EXTERNAL_STORAGE),
                PERMISSION_REQUEST_CODE
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun startRecording() {
        // 创建AudioRecord实例
        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,  // 音频源为麦克风
            SAMPLE_RATE,                    // 采样率
            CHANNEL_CONFIG,                 // 声道配置
            AUDIO_FORMAT,                   // 音频格式
            BUFFER_SIZE                     // 缓冲区大小
        )

        // 准备文件路径
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
            "AudioRecordDemo")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        wavFile = File(dir, "recording.wav")

        // 检查AudioRecord是否初始化成功并开始录音
        if (audioRecord?.state == AudioRecord.STATE_INITIALIZED) {
            audioRecord?.startRecording()
            isRecording = true

            // 创建录音线程
            recordingThread = Thread {
                writeAudioDataToFile()
            }
            recordingThread?.start()
            Toast.makeText(this, "录音开始", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "初始化AudioRecord失败", Toast.LENGTH_SHORT).show()
        }
    }

    private fun writeAudioDataToFile() {
        val data = ByteArray(BUFFER_SIZE)
        var fos: FileOutputStream? = null
        try {
            fos = FileOutputStream(wavFile)

            // 先写入WAV头部的占位符，后面再来填充实际数据
            val wavHeader = ByteArray(44)
            fos.write(wavHeader)

            var totalAudioLen = 0L

            while (isRecording) {
                val read = audioRecord?.read(data, 0, BUFFER_SIZE) ?: -1
                if (read != AudioRecord.ERROR_INVALID_OPERATION && read != AudioRecord.ERROR_BAD_VALUE && read > 0) {
                    fos.write(data, 0, read)
                    totalAudioLen += read

                    // 更新UI的进度条（需要在主线程）
                    runOnUiThread {
                        recordingProgressBar.progress = (totalAudioLen / 1024).toInt() // 显示KB
                        fileInfoTextView.text = "已录制: ${totalAudioLen / 1024} KB"
                    }
                }
            }

            // 文件写入完成，关闭流
            fos.close()

            // 更新WAV头部信息
            updateWavHeader(wavFile, totalAudioLen)

        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    private fun updateWavHeader(wavFile: File, totalAudioLen: Long) {
        try {
            val fis = FileInputStream(wavFile)
            val data = ByteArray(wavFile.length().toInt())
            fis.read(data)
            fis.close()

            val totalDataLen = wavFile.length() - 8
            val channels = 1 // mono
            val byteRate = SAMPLE_RATE * channels * 2 // 16bit

            val header = ByteArray(44)

            // RIFF/WAVE 头部
            header[0] = 'R'.toByte();
            header[1] = 'I'.toByte();
            header[2] = 'F'.toByte();
            header[3] = 'F'.toByte()
            header[4] = (totalDataLen and 0xffL).toByte()
            header[5] = ((totalDataLen shr 8) and 0xffL).toByte()
            header[6] = ((totalDataLen shr 16) and 0xffL).toByte()
            header[7] = ((totalDataLen shr 24) and 0xffL).toByte()
            header[8] = 'W'.toByte(); header[9] = 'A'.toByte(); header[10] = 'V'.toByte(); header[11] = 'E'.toByte()
            header[12] = 'f'.toByte(); header[13] = 'm'.toByte(); header[14] = 't'.toByte(); header[15] = ' '.toByte()
            header[16] = 16 // PCM格式长度
            header[17] = 0
            header[18] = 0
            header[19] = 0
            header[20] = 1 // PCM格式
            header[21] = 0
            header[22] = channels.toByte() // 声道数
            header[23] = 0
            header[24] = (SAMPLE_RATE and 0xff).toByte()
            header[25] = ((SAMPLE_RATE shr 8) and 0xff).toByte()
            header[26] = ((SAMPLE_RATE shr 16) and 0xff).toByte()
            header[27] = ((SAMPLE_RATE shr 24) and 0xff).toByte()
            header[28] = (byteRate and 0xff).toByte()
            header[29] = ((byteRate shr 8) and 0xff).toByte()
            header[30] = ((byteRate shr 16) and 0xff).toByte()
            header[31] = ((byteRate shr 24) and 0xff).toByte()
            header[32] = (channels * 2).toByte() // block align
            header[33] = 0
            header[34] = 16 // 每个采样点的位数
            header[35] = 0
            header[36] = 'd'.toByte(); header[37] = 'a'.toByte(); header[38] = 't'.toByte(); header[39] = 'a'.toByte()
            header[40] = (totalAudioLen and 0xffL).toByte()
            header[41] = ((totalAudioLen shr 8) and 0xffL).toByte()
            header[42] = ((totalAudioLen shr 16) and 0xffL).toByte()
            header[43] = ((totalAudioLen shr 24) and 0xffL).toByte()

            val fos = FileOutputStream(wavFile)
            fos.write(header)
            fos.write(data, 44, data.size - 44)
            fos.close()

            // 更新UI显示文件信息
            runOnUiThread {
                fileInfoTextView.text = "WAV文件已保存: ${wavFile.absolutePath}\n大小: ${wavFile.length() / 1024} KB"
            }

        } catch (e: IOException) {
            e.printStackTrace()
        }
    }

    private fun stopRecording() {
        audioRecord?.let {
            isRecording = false
            if (it.state == AudioRecord.STATE_INITIALIZED) {
                it.stop()
            }
            it.release()
            audioRecord = null

            try {
                recordingThread?.join()
            } catch (e: InterruptedException) {
                e.printStackTrace()
            }

            Toast.makeText(this, "录音已停止", Toast.LENGTH_SHORT).show()
        }
    }

    private fun playWavFile() {
        try {
            val fis = FileInputStream(wavFile)
            // 跳过WAV头44字节
            fis.skip(44)

            val data = ByteArray((wavFile.length() - 44).toInt())
            fis.read(data)
            fis.close()

            val outputChannelConfig = AudioFormat.CHANNEL_OUT_MONO
            val audioTrack = AudioTrack(
                AudioManager.STREAM_MUSIC,  // 音频流类型
                SAMPLE_RATE,                // 采样率
                outputChannelConfig,         // 输出声道配置
                AUDIO_FORMAT,                // 音频格式
                data.size,                   // 缓冲区大小
                AudioTrack.MODE_STATIC       // 播放模式
            )

            audioTrack.write(data, 0, data.size)
            audioTrack.play()

            // 创建播放完成监听器
            audioTrack.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                override fun onMarkerReached(track: AudioTrack) {
                    runOnUiThread {
                        statusTextView.text = "状态: 播放完成"
                    }
                    track.release()
                }

                override fun onPeriodicNotification(track: AudioTrack) {
                    // 不需要处理周期性通知
                }
            })

            // 设置播放结束标记
            audioTrack.notificationMarkerPosition = data.size / 2 // 16位双字节格式，单声道

            Toast.makeText(this, "正在播放WAV文件", Toast.LENGTH_SHORT).show()
        } catch (e: IOException) {
            e.printStackTrace()
            Toast.makeText(this, "播放WAV文件出错", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // 确保释放资源
        audioRecord?.let {
            if (it.state == AudioRecord.STATE_INITIALIZED) {
                it.stop()
            }
            it.release()
            audioRecord = null
        }
    }
}