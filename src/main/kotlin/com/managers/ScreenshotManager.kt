package com.tiktokbot.managers

import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class ScreenshotManager(private val adbPath: String, private val deviceId: String) {

    fun captureScreenshot(): File {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss").format(Date())
        val screenshotDir = File("screenshots")
        screenshotDir.mkdirs()

        val screenshotFile = File(screenshotDir, "screenshot_${deviceId}_${timestamp}.png")

        try {
            val process = ProcessBuilder(
                adbPath, "-s", deviceId, "shell", "screencap", "-p"
            ).start()

            val bytes = process.inputStream.readAllBytes()

            if (bytes.isEmpty()) {
                throw RuntimeException("Screenshot capture returned empty data")
            }

            screenshotFile.writeBytes(bytes)

            if (!screenshotFile.exists() || screenshotFile.length() == 0L) {
                throw RuntimeException("Screenshot file was not created or is empty")
            }

            println("✓ Screenshot captured: ${screenshotFile.absolutePath} (size: ${screenshotFile.length()} bytes)")
            return screenshotFile

        } catch (e: Exception) {
            throw RuntimeException("Failed to capture screenshot: ${e.message}", e)
        }
    }

    fun captureQuickScreenshot(): String {
        try {
            val process = ProcessBuilder(
                adbPath, "-s", deviceId, "shell", "screencap", "-p"
            ).start()

            val bytes = process.inputStream.readAllBytes()
            return Base64.getEncoder().encodeToString(bytes)

        } catch (e: Exception) {
            throw RuntimeException("Failed to capture quick screenshot: ${e.message}", e)
        }
    }

    fun convertImageToBase64(imageFile: File): String {
        if (!imageFile.exists()) {
            throw RuntimeException("Image file does not exist: ${imageFile.absolutePath}")
        }

        if (imageFile.length() == 0L) {
            throw RuntimeException("Image file is empty: ${imageFile.absolutePath}")
        }

        val bytes = imageFile.readBytes()
        val base64 = Base64.getEncoder().encodeToString(bytes)
        println("✓ Base64 screenshot created (length: ${base64.length})")
        return base64
    }
}