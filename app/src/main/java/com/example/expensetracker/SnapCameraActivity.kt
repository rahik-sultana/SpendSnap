package com.example.expensetracker

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import java.io.File

/**
 * Custom Obsidian & Lime camera screen for SpendSnap AI Scan, using CameraX.
 * Returns RESULT_OK with EXTRA_CAPTURED_URI on capture or gallery selection.
 */
class SnapCameraActivity : AppCompatActivity() {

    private var imageCapture: ImageCapture? = null
    private var camera: Camera? = null
    private var flashOn = false
    private var capturing = false

    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_CAPTURED_URI, uri.toString()))
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_snap_camera)

        findViewById<View>(R.id.layoutCameraTopBar).applySystemBarInsets(bottom = false)
        findViewById<View>(R.id.layoutCameraBottomBar).applySystemBarInsets(top = false)

        val previewView = findViewById<PreviewView>(R.id.cameraPreviewView)
        val btnClose = findViewById<ImageView>(R.id.btnCameraClose)
        val btnFlash = findViewById<TextView>(R.id.btnCameraFlash)
        val btnGallery = findViewById<ImageView>(R.id.btnCameraGallery)
        val btnShutter = findViewById<View>(R.id.btnCameraShutter)

        btnClose.setOnClickListener {
            HapticHelper.tap(it)
            finish()
        }

        btnGallery.setOnClickListener {
            HapticHelper.tap(it)
            galleryLauncher.launch("image/*")
        }

        btnFlash.setOnClickListener {
            HapticHelper.tap(it)
            flashOn = !flashOn
            camera?.cameraControl?.enableTorch(flashOn)
            btnFlash.text = if (flashOn) "Flash On" else "Flash Off"
        }

        btnShutter.setOnClickListener {
            if (capturing) return@setOnClickListener
            val cap = imageCapture ?: return@setOnClickListener
            capturing = true
            HapticHelper.confirm(it)
            btnShutter.animate().scaleX(0.90f).scaleY(0.90f).setDuration(80).withEndAction {
                btnShutter.animate().scaleX(1f).scaleY(1f).setDuration(120).start()
            }.start()

            val snapDir = File(cacheDir, "snap").apply { mkdirs() }
            val outFile = File(snapDir, "snap_${System.currentTimeMillis()}.jpg")
            val outputOptions = ImageCapture.OutputFileOptions.Builder(outFile).build()

            cap.takePicture(
                outputOptions,
                ContextCompat.getMainExecutor(this),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        val uri = outputFileResults.savedUri ?: Uri.fromFile(outFile)
                        setResult(Activity.RESULT_OK, Intent().putExtra(EXTRA_CAPTURED_URI, uri.toString()))
                        finish()
                    }

                    override fun onError(exception: ImageCaptureException) {
                        capturing = false
                        Toast.makeText(this@SnapCameraActivity, "Could not capture photo", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }

        startCamera(previewView, btnFlash)
    }

    private fun startCamera(previewView: PreviewView, btnFlash: TextView) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            try {
                val provider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()
                imageCapture = capture

                provider.unbindAll()
                val cam = provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture)
                camera = cam
                btnFlash.visibility = if (cam.cameraInfo.hasFlashUnit()) View.VISIBLE else View.INVISIBLE
            } catch (_: Exception) {
                Toast.makeText(this, "Camera unavailable", Toast.LENGTH_SHORT).show()
                finish()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    companion object {
        const val EXTRA_CAPTURED_URI = "extra_captured_uri"
    }
}
