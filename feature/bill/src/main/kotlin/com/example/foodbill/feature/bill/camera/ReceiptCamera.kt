package com.example.foodbill.feature.bill.camera

import android.content.Context
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.foodbill.core.domain.capture.FrameReadiness
import com.example.foodbill.core.domain.capture.SteadyFrameDetector
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

internal class ReceiptCamera(private val context: Context) {
    private val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private val detector = SteadyFrameDetector()
    private val imageCapture = ImageCapture.Builder()
        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
        .build()
    private var provider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var torchEnabled = false

    @Volatile
    private var released = false

    fun bind(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        onReadiness: (FrameReadiness) -> Unit,
        onError: () -> Unit,
    ) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener(
            {
                if (released) return@addListener
                runCatching {
                    val cameraProvider = future.get()
                    val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { it.setAnalyzer(analysisExecutor) { image -> onReadiness(analyze(image)) } }
                    cameraProvider.unbindAll()
                    camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageCapture,
                        analysis,
                    )
                    provider = cameraProvider
                    camera?.cameraControl?.enableTorch(torchEnabled)
                }.onFailure { onError() }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    fun setTorch(enabled: Boolean) {
        torchEnabled = enabled
        camera?.cameraControl?.enableTorch(enabled)
    }

    fun resetSteadiness() {
        if (!released) analysisExecutor.execute { detector.reset() }
    }

    fun capture(file: File, onSaved: () -> Unit, onError: () -> Unit) {
        imageCapture.takePicture(
            ImageCapture.OutputFileOptions.Builder(file).build(),
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    if (!released) onSaved()
                }

                override fun onError(exception: ImageCaptureException) {
                    if (!released) onError()
                }
            },
        )
    }

    fun release() {
        released = true
        provider?.unbindAll()
        provider = null
        camera = null
        analysisExecutor.shutdown()
    }

    private fun analyze(image: ImageProxy): FrameReadiness = image.use {
        val plane = it.planes.first()
        val buffer = plane.buffer
        val bytes = ByteArray(buffer.remaining()).also(buffer::get)
        detector.onFrame(bytes, it.width, it.height, plane.rowStride)
    }
}
