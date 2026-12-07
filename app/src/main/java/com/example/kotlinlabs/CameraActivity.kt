package com.example.kotlinlabs

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import java.io.File

class CameraActivity : BaseActivity(R.layout.activity_camera) {
    private lateinit var previewView: PreviewView
    private lateinit var photoView: ImageView
    private var imageCapture: ImageCapture? = null
    private var lastPhoto: String? = null
    private var takingPhoto = false

    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startCamera() else message("Нет разрешения на камеру")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        previewView = findViewById(R.id.previewView)
        photoView = findViewById(R.id.photoView)
        previewView.implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        lastPhoto = savedInstanceState?.getString("photo")
        lastPhoto?.let { showPhoto(File(it)) }
        findViewById<Button>(R.id.buttonPhoto).setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                permission.launch(Manifest.permission.CAMERA)
            } else takePhoto()
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else permission.launch(Manifest.permission.CAMERA)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("photo", lastPhoto)
        super.onSaveInstanceState(outState)
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            if (isDestroyed || isFinishing) return@addListener
            try {
                val provider = future.get()
                val selector = if (provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                    CameraSelector.DEFAULT_BACK_CAMERA
                } else CameraSelector.DEFAULT_FRONT_CAMERA
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val capture = ImageCapture.Builder().build()
                provider.unbindAll()
                provider.bindToLifecycle(this, selector, preview, capture)
                imageCapture = capture
            } catch (e: Exception) {
                message("Ошибка запуска камеры")
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun takePhoto() {
        val capture = imageCapture ?: run {
            message("Камера ещё не готова")
            return
        }
        if (takingPhoto) return
        takingPhoto = true
        previewView.display?.let { capture.targetRotation = it.rotation }
        val file = File(filesDir, "photo_${System.currentTimeMillis()}.jpg")
        val options = ImageCapture.OutputFileOptions.Builder(file).build()
        capture.takePicture(options, ContextCompat.getMainExecutor(this), object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                takingPhoto = false
                if (isDestroyed) return
                lastPhoto = file.absolutePath
                showPhoto(file)
                message("Фотография сохранена")
            }
            override fun onError(exception: ImageCaptureException) {
                takingPhoto = false
                if (!isDestroyed) message("Ошибка фотографирования")
            }
        })
    }

    private fun showPhoto(file: File) {
        if (!file.exists()) return
        photoView.visibility = View.VISIBLE
        photoView.setImageURI(Uri.fromFile(file))
    }
}
