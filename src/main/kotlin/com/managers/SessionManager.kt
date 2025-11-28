package com.tiktokbot.managers

import io.appium.java_client.android.AndroidDriver

class SessionManager(
    private val deviceManager: DeviceManager,
    private val driver: AndroidDriver,
    private val tiktokEngager: TikTokEngager,
    private val appPackage: String,
    private val appActivity: String
) {
    private val fileLogger = FileLogger("Session")

    fun executeWithRecovery(action: () -> Boolean, name: String): Boolean {
        return try {
            fileLogger.info("Executing: $name")
            val result = action()
            if (result) fileLogger.success("$name Success") else fileLogger.warn("$name Failed")
            result
        } catch (e: Exception) {
            fileLogger.error("$name Error: ${e.message}")
            false
        }
    }
}