package com.tiktokbot.managers

import com.google.protobuf.ByteString
import java.net.HttpURLConnection
import java.net.URL
import java.io.File

object GoogleVisionHelper {
    private const val TEMP_SCREENSHOT = "C:\\keys\\temp_screenshot.png"
    private const val API_KEY = "AIzaSyCcfY9uITW6tjTlw2rAVuX5Z61iztCBHTM"  // ← YOUR KEY

    data class DetectionResult(
        val hasLikeButton: Boolean = false,
        val hasFollowButton: Boolean = false,
        val isFollowing: Boolean = false,
        val isBanned: Boolean = false
    )

    fun analyzeScreenshot(): DetectionResult {
        val imageBytes = File(TEMP_SCREENSHOT).readBytes()
        val base64Image = java.util.Base64.getEncoder().encodeToString(imageBytes)

        val jsonRequest = """
        {
          "requests": [
            {
              "image": { "content": "$base64Image" },
              "features": [
                { "type": "OBJECT_LOCALIZATION", "maxResults": 10 },
                { "type": "TEXT_DETECTION" }
              ]
            }
          ]
        }
        """.trimIndent()

        val url = URL("https://vision.googleapis.com/v1/images:annotate?key=$API_KEY")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.doOutput = true

        conn.outputStream.use { it.write(jsonRequest.toByteArray()) }

        val response = conn.inputStream.bufferedReader().readText()
        conn.disconnect()

        // Simple JSON parsing (good enough for our needs)
        val hasHeart = response.contains("\"name\": \"Heart\"") || response.contains("\"name\": \"heart\"")
        val texts = response.split("\"detectedText\"").drop(1).map { it.split("\"").getOrNull(3) ?: "" }

        return DetectionResult(
            hasLikeButton = hasHeart || texts.any { "like" in it.lowercase() },
            hasFollowButton = texts.any { "follow" in it.lowercase() },
            isFollowing = texts.any { "following" in it.lowercase() },
            isBanned = texts.any { "disabled" in it.lowercase() || "blocked" in it.lowercase() }
        )
    }
}