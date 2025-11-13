package com.tiktokbot.managers

import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.KotlinModule
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.Base64

data class VisionResponse(
    @JsonProperty("responses") val responses: List<VisionApiResponse>?,
    @JsonProperty("error") val error: VisionError?
)

data class VisionApiResponse(
    @JsonProperty("textAnnotations") val textAnnotations: List<TextAnnotation>?,
    @JsonProperty("error") val error: VisionError?
)

data class VisionError(
    @JsonProperty("code") val code: Int?,
    @JsonProperty("message") val message: String?,
    @JsonProperty("status") val status: String?
)

data class TextAnnotation(
    @JsonProperty("description") val description: String?,
    @JsonProperty("boundingPoly") val boundingPoly: BoundingPoly?
)

data class BoundingPoly(
    @JsonProperty("vertices") val vertices: List<Vertex>?
)

data class Vertex(
    @JsonProperty("x") val x: Int?,
    @JsonProperty("y") val y: Int?
)

class VisionAPManager(private val apiKey: String) {
    private val client = HttpClient.newBuilder().build()
    private val visionApiUrl = "https://vision.googleapis.com/v1/images:annotate?key=$apiKey"

    private val objectMapper = ObjectMapper().registerModule(KotlinModule.Builder().build())

    fun analyzeImage(base64Image: String): VisionResponse? {
        try {
            val requestBody = createVisionRequest(base64Image)
            println("? Vision API request body created")

            val request = HttpRequest.newBuilder()
                .uri(URI.create(visionApiUrl))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build()

            val response = client.send(request, HttpResponse.BodyHandlers.ofString())

            if (response.statusCode() != 200) {
                println("? Vision API error: ${response.statusCode()} - ${response.body()}")
                return null
            }

            return objectMapper.readValue(response.body(), VisionResponse::class.java)

        } catch (e: Exception) {
            println("? Vision API call failed: ${e.message}")
            return null
        }
    }

    fun detectTextInImage(base64Image: String): List<String> {
        return analyzeImage(base64Image)?.responses?.firstOrNull()?.textAnnotations
            ?.mapNotNull { it.description }
            ?.distinct()
            ?: emptyList()
    }

    fun containsText(base64Image: String, targetText: String): Boolean {
        val detectedText = detectTextInImage(base64Image)
        return detectedText.any { it.contains(targetText, ignoreCase = true) }
    }

    fun verifyScreenState(base64Image: String, expectedElements: List<String>): Boolean {
        val detectedText = detectTextInImage(base64Image)
        return expectedElements.all { expected ->
            detectedText.any { it.contains(expected, ignoreCase = true) }
        }
    }

    private fun createVisionRequest(base64Image: String): String {
        return """
        {
          "requests": [
            {
              "image": {
                "content": "$base64Image"
              },
              "features": [
                {
                  "type": "TEXT_DETECTION",
                  "maxResults": 10
                }
              ]
            }
          ]
        }
        """.trimIndent()
    }
}