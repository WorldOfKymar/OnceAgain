package com.tiktokbot.managers

import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class ScreenshotManager(private val adbPath: String, private val deviceId: String) {

    /**
     * Captures a screenshot and returns it as a Base64 string.
     * This is used by HybridOCRManager for in-memory processing.
     */
    fun captureQuickScreenshot(): String {
        try {
            // Using 'screencap -p' pipes PNG data directly to stdout
            val process = ProcessBuilder(
                adbPath, "-s", deviceId, "shell", "screencap", "-p"
            ).start()

            val bytes = process.inputStream.readAllBytes()

            // Basic validation to ensure we got data
            if (bytes.isEmpty()) {
                throw RuntimeException("Empty screenshot received from ADB")
            }

            // Convert raw bytes to Base64
            return Base64.getEncoder().encodeToString(bytes)

        } catch (e: Exception) {
            System.err.println("Error capturing quick screenshot: ${e.message}")
            return ""
        }
    }

    /**
     * Captures to a file (useful for debugging/logging failures)
     */
    fun captureScreenshot(): File {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss").format(Date())
        val screenshotDir = File("screenshots")
        if (!screenshotDir.exists()) screenshotDir.mkdirs()

        val screenshotFile = File(screenshotDir, "screenshot_${deviceId}_${timestamp}.png")

        try {
            val process = ProcessBuilder(
                adbPath, "-s", deviceId, "shell", "screencap", "-p"
            ).start()

            val bytes = process.inputStream.readAllBytes()
            screenshotFile.writeBytes(bytes)

            return screenshotFile
        } catch (e: Exception) {
            throw RuntimeException("Failed to capture screenshot file: ${e.message}", e)
        }
    }
}