package com.example.medialearn

import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import android.widget.VideoView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.medialearn.R

/**
 * videoView的使用
 *
 */
class VideoActivity : AppCompatActivity() {

    private lateinit var videoView: VideoView
    private lateinit var playPauseButton: ImageButton
    private lateinit var fullscreenButton: ImageButton
    private lateinit var seekBar: SeekBar
    private lateinit var currentTimeText: TextView
    private lateinit var totalTimeText: TextView
    private lateinit var controlsLayout: LinearLayout

    private val handler = Handler(Looper.getMainLooper())
    private var isFullscreen = false
    private var isPlaying = false
    private var hideControlsRunnable = Runnable { hideControls() }

    // 创建文件选择器启动器
    private val videoPickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            playVideo(it)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_video)

        // 初始化视图
        initializeViews()
        // 设置事件监听器
        setupListeners()
        // 打开文件选择器
        openVideoPicker()
    }

    private fun initializeViews() {
        videoView = findViewById(R.id.videoView)
        playPauseButton = findViewById(R.id.playPauseButton)
        fullscreenButton = findViewById(R.id.fullscreenButton)
        seekBar = findViewById(R.id.seekBar)
        currentTimeText = findViewById(R.id.currentTimeText)
        totalTimeText = findViewById(R.id.totalTimeText)
        controlsLayout = findViewById(R.id.controlsLayout)
    }

    private fun setupListeners() {
        // 视频播放完成监听器
        videoView.setOnCompletionListener {
            playPauseButton.setImageResource(android.R.drawable.ic_media_play)
            isPlaying = false
            handler.removeCallbacks(hideControlsRunnable)
            showControls()
        }

        // 视频准备完成监听器
        videoView.setOnPreparedListener { mediaPlayer ->
            // 获取视频总时长
            val totalDuration = videoView.duration
            seekBar.max = totalDuration
            totalTimeText.text = formatTime(totalDuration)

            // 启动进度更新
            startProgressUpdate()

            // 开始播放
            videoView.start()
            isPlaying = true
            playPauseButton.setImageResource(android.R.drawable.ic_media_pause)

            // 设置自动隐藏控制栏
            scheduleControlsHide()
        }

        // 设置错误监听器
        videoView.setOnErrorListener { _, _, _ ->
            Toast.makeText(this, "视频播放出错", Toast.LENGTH_SHORT).show()
            true
        }

        // 播放/暂停按钮点击事件
        playPauseButton.setOnClickListener {
            togglePlayPause()
        }

        // 全屏按钮点击事件
        fullscreenButton.setOnClickListener {
            toggleFullscreen()
        }

        // 进度条拖动事件
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    videoView.seekTo(progress)
                    currentTimeText.text = formatTime(progress)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {
                // 用户开始拖动时，移除自动隐藏
                handler.removeCallbacks(hideControlsRunnable)
            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                if (isPlaying) {
                    scheduleControlsHide()
                }
            }
        })

        // 视频区域点击事件，用于显示/隐藏控制栏
        videoView.setOnClickListener {
            if (controlsLayout.visibility == View.VISIBLE) {
                hideControls()
            } else {
                showControls()
                if (isPlaying) {
                    scheduleControlsHide()
                }
            }
        }
    }

    private fun openVideoPicker() {
        videoPickerLauncher.launch("video/*")
    }

    private fun playVideo(uri: Uri) {
        try {
            videoView.setVideoURI(uri)
            currentTimeText.text = formatTime(0)
            seekBar.progress = 0
        } catch (e: Exception) {
            Toast.makeText(this, "无法播放该视频", Toast.LENGTH_SHORT).show()
            e.printStackTrace()
        }
    }

    private fun togglePlayPause() {
        if (isPlaying) {
            videoView.pause()
            playPauseButton.setImageResource(android.R.drawable.ic_media_play)
            handler.removeCallbacks(hideControlsRunnable)
        } else {
            videoView.start()
            playPauseButton.setImageResource(android.R.drawable.ic_media_pause)
            scheduleControlsHide()
        }
        isPlaying = !isPlaying
    }

    private fun toggleFullscreen() {
        if (isFullscreen) {
            // 退出全屏
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            fullscreenButton.setImageResource(android.R.drawable.ic_menu_crop)
            showSystemUI()
        } else {
            // 进入全屏
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            fullscreenButton.setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            hideSystemUI()
        }
        isFullscreen = !isFullscreen
    }

    private fun startProgressUpdate() {
        handler.post(object : Runnable {
            override fun run() {
                if (videoView.isPlaying) {
                    val currentPosition = videoView.currentPosition
                    seekBar.progress = currentPosition
                    currentTimeText.text = formatTime(currentPosition)
                }
                handler.postDelayed(this, 1000) // 每秒更新一次
            }
        })
    }

    private fun formatTime(timeMs: Int): String {
        val totalSeconds = timeMs / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format("%02d:%02d", minutes, seconds)
    }

    private fun showControls() {
        controlsLayout.visibility = View.VISIBLE
    }

    private fun hideControls() {
        controlsLayout.visibility = View.GONE
    }

    private fun scheduleControlsHide() {
        handler.removeCallbacks(hideControlsRunnable)
        handler.postDelayed(hideControlsRunnable, 3000) // 3秒后隐藏控制栏
    }

    private fun hideSystemUI() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).let { controller ->
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private fun showSystemUI() {

        WindowCompat.setDecorFitsSystemWindows(window, true)
        WindowInsetsControllerCompat(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
    }

    override fun onPause() {
        super.onPause()
        // 暂停时保存当前位置
        if (videoView.isPlaying) {
            videoView.pause()
            isPlaying = false
            playPauseButton.setImageResource(android.R.drawable.ic_media_play)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
    }
}