package com.example.hairstylesuggestion

import android.annotation.SuppressLint
import android.graphics.PointF
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import kotlin.math.abs

class FaceAnalyzer(private val onFaceDetected: (FaceShape?) -> Unit) : ImageAnalysis.Analyzer {

    private val options = FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
        .build()

    private val detector = FaceDetection.getClient(options)

    @SuppressLint("UnsafeOptInUsageError")
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage != null) {
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            detector.process(image)
                .addOnSuccessListener { faces ->
                    if (faces.isNotEmpty()) {
                        val face = faces[0]
                        val shape = calculateFaceShape(face)
                        onFaceDetected(shape)
                    } else {
                        onFaceDetected(null)
                    }
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
        } else {
            imageProxy.close()
        }
    }

    private fun calculateFaceShape(face: Face): FaceShape {
        val bounds = face.boundingBox
        val width = bounds.width().toFloat()
        val height = bounds.height().toFloat()
        val ratio = height / width

        // Get landmarks for better precision
        val leftEar = face.getLandmark(FaceLandmark.LEFT_EAR)?.position
        val rightEar = face.getLandmark(FaceLandmark.RIGHT_EAR)?.position
        val cheekWidth = if (leftEar != null && rightEar != null) abs(leftEar.x - rightEar.x) else width

        return when {
            ratio > 1.5f -> FaceShape.OBLONG
            ratio < 1.1f -> FaceShape.ROUND
            abs(width - height) < width * 0.1f -> FaceShape.SQUARE
            ratio > 1.2f && ratio < 1.4f -> FaceShape.OVAL
            else -> FaceShape.HEART // Default/Fallback
        }
    }
}
