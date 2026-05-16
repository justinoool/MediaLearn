package com.example.medialearn

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.io.File
import java.io.IOException

class MediaActivity : AppCompatActivity() {

    private val RECORD_AUDIO_REQUEST_CODE = 101
    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var audioFilePath: String? = null
    private var isRecording = false
    private var audioUri: Uri? = null
    private lateinit var recordButton: Button
    private lateinit var stopButton: Button
    private lateinit var playButton: Button
    private lateinit var statusTextView: TextView
     val TAG = "MediaActivity"
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_media)


        // 初始化UI组件
        recordButton = findViewById(R.id.recordButton)
        stopButton = findViewById(R.id.stopButton)
        playButton = findViewById(R.id.playButton)
        statusTextView = findViewById(R.id.statusTextView)

        // 设置按钮初始状态
        stopButton.isEnabled = false
        playButton.isEnabled = false

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED
            || ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) != PackageManager.PERMISSION_GRANTED
        ) {

            ActivityCompat.requestPermissions(
                this,
                arrayOf(
                    Manifest.permission.RECORD_AUDIO,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                ), RECORD_AUDIO_REQUEST_CODE
            )
        }
//        // 设置音频文件路径
//        audioFilePath = "${getExternalFilesDir(Environment.DIRECTORY_MUSIC)?.absolutePath}/recording.3gp"
//        Log.d(TAG, "onCreate: "+audioFilePath)
          // 设置按钮点击事件
        recordButton.setOnClickListener {
            startRecording()
        }

        stopButton.setOnClickListener {
            stopRecording()
        }

        playButton.setOnClickListener {
            playRecording()
        }


    }

    private fun playRecording() {
        // 确保之前的player已经释放
        releaseMediaPlayer()
        mediaPlayer = MediaPlayer().apply {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && audioUri != null) {
                    setDataSource(applicationContext, audioUri!!)
                } else {
                    setDataSource(audioFilePath)
                }

                prepare()
                start()

                // 更新UI
                statusTextView.text = "正在播放..."
                recordButton.isEnabled = false
                stopButton.isEnabled = true
                playButton.isEnabled = false

                // 播放完成后的监听器
                setOnCompletionListener {
                    statusTextView.text = "播放完成"
                    recordButton.isEnabled = true
                    stopButton.isEnabled = false
                    playButton.isEnabled = true
                    releaseMediaPlayer()
                }
            } catch (e: IOException) {
                e.printStackTrace()
                Toast.makeText(this@MediaActivity, "播放失败", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun releaseMediaPlayer() {
        mediaPlayer?.apply {
            if (isPlaying) {
                stop()
            }
            release()
        }
        mediaPlayer = null
    }

    private fun stopRecording() {
        if (isRecording) {
            mediaRecorder?.apply {
                stop()
                release()
            }
            mediaRecorder = null
            isRecording = false

            // 对于Android 10+，完成文件的IS_PENDING状态
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && audioUri != null) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.Audio.Media.IS_PENDING, 0)
                }
                contentResolver.update(audioUri!!, contentValues, null, null)
            }

            // 更新UI
            statusTextView.text = "录音已完成"
            recordButton.isEnabled = true
            stopButton.isEnabled = false
            playButton.isEnabled = true
        }
    }

    private fun startRecording() {
        releaseMediaRecorder();

        // 获取文件路径或URI
        audioFilePath = getAudioFilePath()

        mediaRecorder = MediaRecorder().apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
            setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
            // 根据不同Android版本设置输出
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && audioUri != null) {
                try {
                    val descriptor = applicationContext.contentResolver
                        .openFileDescriptor(audioUri!!, "w")?.fileDescriptor
                    if (descriptor != null) {
                        setOutputFile(descriptor)
                    }
                } catch (e: IOException) {
                    e.printStackTrace()
                    Toast.makeText(this@MediaActivity, "无法创建录音文件", Toast.LENGTH_SHORT).show()
                    return@apply
                }
            } else {
                setOutputFile(audioFilePath)
            }

            try {
                prepare()
                start()
                isRecording = true

                statusTextView.text = "正在录音..."
                recordButton.isEnabled = false
                stopButton.isEnabled = true
                playButton.isEnabled = false
            } catch (e: Exception) {
                TODO("Not yet implemented")
                e.printStackTrace()
                Toast.makeText(this@MediaActivity, "录音准备失败", Toast.LENGTH_SHORT).show()
            }

        }
    }
    // 使用MediaStore API保存到公共媒体目录（Android 10+兼容方式）
    private fun getAudioFilePath(): String {
        // 对于Android 10及以上版本
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, "my_recording.3gp")
                put(MediaStore.Audio.Media.MIME_TYPE, "audio/3gpp")
                put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_MUSIC)
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }

            val resolver = applicationContext.contentResolver
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, contentValues)

            // 保存uri以便后续使用
            audioUri = uri

            return uri?.toString() ?: ""
        }
        // 对于Android 9及以下版本
        else {
            val musicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
            if (!musicDir.exists()) {
                musicDir.mkdirs()
            }
            val file = File(musicDir, "my_recording.3gp")
            return file.absolutePath
        }
    }
    private fun releaseMediaRecorder() {
        mediaRecorder?.apply {
            if (isRecording) {
                try {
                    stop()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            release()
        }
        mediaRecorder = null
        isRecording = false
    }


    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if(requestCode == RECORD_AUDIO_REQUEST_CODE){
            if(grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED){
                Toast.makeText(this, "录音权限已授予", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "录音权限被拒绝，应用可能无法正常工作", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        releaseMediaRecorder()
        releaseMediaPlayer()
    }
}