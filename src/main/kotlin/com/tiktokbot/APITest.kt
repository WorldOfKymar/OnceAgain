package com.tiktokbot

import com.tiktokbot.managers.VisionAPManager
import java.io.File
import java.util.Base64

fun main() {
    println("=== SIMPLE VISION API TEST ===")

    // Read API key from config
    val config = java.util.Properties()
    try {
        config.load(object {}.javaClass.getResourceAsStream("/config.properties"))
    } catch (e: Exception) {
        println("? Failed to load config: ${e.message}")
        return
    }

    val apiKey = config.getProperty("google.vision.api.key", "").trim()

    if (apiKey.isEmpty()) {
        println("? API key not found in config")
        return
    }

    // Validate API key format
    if (!apiKey.startsWith("AIza")) {
        println("? API key format incorrect - should start with 'AIza'")
        return
    }

    println("? API key format correct")
    println("? API key (first 10 chars): ${apiKey.take(10)}...")

    // Test with a sample image or existing screenshot
    println("Testing Vision API...")

    val visionManager = VisionAPManager(apiKey)

    // Try to use an existing screenshot or create a simple test
    val testImageFile = findLatestScreenshot()
    if (testImageFile != null && testImageFile.exists()) {
        println("? Using existing screenshot: ${testImageFile.name}")
        testWithImageFile(visionManager, testImageFile)
    } else {
        println("? No existing screenshots found, testing with API call structure...")
        // Test API connectivity with a minimal request
        testApiConnectivity(visionManager)
    }
}

fun findLatestScreenshot(): File? {
    val screenshotDir = File("screenshots")
    if (!screenshotDir.exists()) return null

    return screenshotDir.listFiles { file -> file.name.endsWith(".png") }
        ?.maxByOrNull { it.lastModified() }
}

fun testWithImageFile(visionManager: VisionAPManager, imageFile: File) {
    try {
        val base64Image = java.util.Base64.getEncoder().encodeToString(imageFile.readBytes())
        val response = visionManager.analyzeImage(base64Image)

        if (response != null) {
            println("? Vision API test successful!")
            println("? Found ${response.responses?.firstOrNull()?.textAnnotations?.size ?: 0} text annotations")
        } else {
            println("? Vision API returned null response")
        }
    } catch (e: Exception) {
        println("? Vision API test failed: ${e.message}")
    }
}

fun testApiConnectivity(visionManager: VisionAPManager) {
    // Test with a very small base64 string (1x1 transparent pixel)
    val testPixel = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg=="

    try {
        val response = visionManager.analyzeImage(testPixel)
        if (response != null) {
            println("? Vision API connectivity test passed")
        } else {
            println("? Vision API connectivity test failed - check API key")
        }
    } catch (e: Exception) {
        println("? Vision API connectivity test failed: ${e.message}")
    }
}