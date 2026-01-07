package com.example.myfirstapp

class GestureDetector(
    private val onLandmarksReady: (List<Float>) -> Unit
) {

    /**
     * Call this when MediaPipe gives you landmarks
     */
    fun onHandLandmarksDetected(landmarks: List<Float>) {
        if (landmarks.size == 63) {
            onLandmarksReady(landmarks)
        }
    }

    /**
     * TEMP: simulate threat for testing (remove later)
     */
    fun simulateThreat() {
        val fakeLandmarks = List(63) { 0.5f }
        onLandmarksReady(fakeLandmarks)
    }
}

