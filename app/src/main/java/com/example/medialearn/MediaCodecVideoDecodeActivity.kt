package com.example.medialearn

import android.net.Uri
import android.os.Bundle
import android.view.Surface
import android.view.SurfaceHolder
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.medialearn.data.media.AndroidVideoSurfaceDecoder
import com.example.medialearn.databinding.ActivityMediaCodecVideoDecodeBinding

class MediaCodecVideoDecodeActivity : AppCompatActivity(), SurfaceHolder.Callback {
    private lateinit var binding: ActivityMediaCodecVideoDecodeBinding
    private var currentSurface: Surface? = null
    private var pendingUri: Uri? = null

    private val decoder by lazy {
        AndroidVideoSurfaceDecoder(
            context = this,
            listener = object : AndroidVideoSurfaceDecoder.Listener {
                override fun onStatusChanged(message: String) {
                    binding.statusText.text = message
                }

                override fun onError(message: String, error: Throwable?) {
                    binding.statusText.text = message
                    Toast.makeText(this@MediaCodecVideoDecodeActivity, message, Toast.LENGTH_SHORT).show()
                }

                override fun onCompleted() {
                    binding.statusText.text = "解码完成：视频 sample 已全部送入 MediaCodec"
                }
            }
        )
    }

    private val videoPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        pendingUri = uri
        playWhenSurfaceReady()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMediaCodecVideoDecodeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applySystemBars()
        binding.statusText.text = "请选择本地视频文件。本页只解码视频轨，暂时不播放声音。"
        // SurfaceView 有自己独立的 Surface，生命周期和普通 View 不完全一样，必须等 callback 回来再交给解码器。
        binding.videoSurface.holder.addCallback(this)
        binding.videoSurface.holder.setKeepScreenOn(true)
        binding.pickFileButton.setOnClickListener { videoPickerLauncher.launch(arrayOf("video/*")) }
        binding.stopButton.setOnClickListener { stopDecode("已停止解码") }
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        currentSurface = holder.surface
        playWhenSurfaceReady()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        currentSurface = null
        stopDecode("Surface 已销毁，解码器资源已释放")
    }

    override fun onStop() {
        super.onStop()
        stopDecode("页面离开，解码器资源已释放")
    }

    override fun onDestroy() {
        binding.videoSurface.holder.removeCallback(this)
        decoder.stop()
        super.onDestroy()
    }

    private fun applySystemBars() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { view, insets ->
            val systemBars: Insets = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun playWhenSurfaceReady() {
        val uri = pendingUri ?: return
        val surface = currentSurface ?: run {
            binding.statusText.text = "等待 SurfaceView 准备好画布"
            return
        }
        if (!surface.isValid) {
            binding.statusText.text = "SurfaceView 画布还不可用，等待重新创建"
            return
        }
        binding.statusText.text = "开始准备解码"
        decoder.play(uri, surface)
    }

    private fun stopDecode(message: String) {
        decoder.stop()
        binding.statusText.text = message
    }
}
