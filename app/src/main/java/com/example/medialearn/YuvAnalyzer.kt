package com.example.medialearn

import android.graphics.ImageFormat
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import java.nio.ByteBuffer

class YuvAnalyzer(private val onYuvData: (YuvData) -> Unit) : ImageAnalysis.Analyzer {

    data class YuvData(
        val width: Int,
        val height: Int,
        val yBuffer: ByteBuffer,
        val uBuffer: ByteBuffer,
        val vBuffer: ByteBuffer,
        val yRowStride: Int,
        val uvRowStride: Int,
        val uvPixelStride: Int
    )

    companion object {
        private const val TAG = "YuvAnalyzer"
    }

    override fun analyze(image: ImageProxy) {
        try {
            if (image.format == ImageFormat.YUV_420_888) {
                val yuvData = extractYuvData(image)
                onYuvData(yuvData)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to extract YUV data", e)
        } finally {
            image.close()
        }
    }

    private fun extractYuvData(image: ImageProxy): YuvData {
        val planes = image.planes
        val yBuffer = planes[0].buffer
        val uBuffer = planes[1].buffer
        val vBuffer = planes[2].buffer

        return YuvData(
            width = image.width,
            height = image.height,
            yBuffer = yBuffer,
            uBuffer = uBuffer,
            vBuffer = vBuffer,
            yRowStride = planes[0].rowStride,
            uvRowStride = planes[1].rowStride,
            uvPixelStride = planes[1].pixelStride
        )
    }
}
