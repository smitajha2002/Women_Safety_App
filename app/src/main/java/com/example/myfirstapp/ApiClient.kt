package com.example.myfirstapp

import android.util.Log
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

object ApiClient {

    // ✅ USE PC IP + FLASK PORT
    private const val SERVER_URL = "http://192.168.31.220:5000/predict"

    private val client = OkHttpClient()

    fun sendLandmarks(
        landmarks: List<Float>,
        callback: (Int, Float) -> Unit
    ) {
        try {
            val json = JSONObject()
            json.put("landmarks", JSONArray(landmarks))

            val body = json.toString()
                .toRequestBody("application/json".toMediaType())

            val request = Request.Builder()
                .url(SERVER_URL)
                .post(body)
                .build()

            client.newCall(request).enqueue(object : Callback {

                override fun onFailure(call: Call, e: IOException) {
                    Log.e("API", "Request failed: ${e.message}")
                }

                override fun onResponse(call: Call, response: Response) {
                    response.body?.string()?.let {
                        val obj = JSONObject(it)
                        val threat = obj.getInt("threat")
                        val confidence = obj.getDouble("confidence").toFloat()
                        callback(threat, confidence)
                    }
                }
            })
        } catch (e: Exception) {
            Log.e("API", "Error: ${e.message}")
        }
    }
}
