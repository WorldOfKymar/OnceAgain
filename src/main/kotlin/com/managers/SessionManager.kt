package com.tiktokbot.managers

import io.appium.java_client.android.AndroidDriver

class SessionManager(
    private val deviceManager: DeviceManager,
    private val driver: AndroidDriver,
    private val tiktokEngager: TikTokEngager,
    private val appPackage: String,
    private val appActivity: String
) {
    private var consecutiveFailures = 0
    private val maxConsecutiveFailures = 3

    fun executeWithRecovery(action: () -> Boolean, actionName: String): Boolean {
        return try {
            println("🔄 Executing: $actionName")
            val result = action()
            if (result) {
                consecutiveFailures = 0
                println("✅ $actionName completed successfully")
                true
            } else {
                consecutiveFailures++
                println("⚠️ $actionName failed (consecutive failures: $consecutiveFailures)")
                if (consecutiveFailures >= maxConsecutiveFailures) {
                    recoverFromFailures()
                }
                false
            }
        } catch (e: Exception) {
            consecutiveFailures++
            println("❌ $actionName failed with exception: ${e.message}")
            if (consecutiveFailures >= maxConsecutiveFailures) {
                recoverFromFailures()
            }
            false
        }
    }

    private fun recoverFromFailures() {
        println("🚑 Multiple consecutive failures detected - attempting recovery...")

        val recoveryActions = listOf(
            {
                println("🔄 Recovery: Navigating to For You page...")
                tiktokEngager.navigateToForYouPage()
            },
            {
                println("🔄 Recovery: Bringing app to foreground...")
                deviceManager.bringAppToForeground(appPackage, appActivity)
            },
            {
                println("🔄 Recovery: Activating app...")
                driver.activateApp(appPackage)
                Thread.sleep(5000)
                true
            },
            {
                println("🔄 Recovery: Force stopping and restarting app...")
                deviceManager.forceStopApp(appPackage)
                Thread.sleep(2000)
                deviceManager.bringAppToForeground(appPackage, appActivity)
            }
        )

        for ((index, recoveryAction) in recoveryActions.withIndex()) {
            println("🔄 Attempting recovery strategy ${index + 1}/${recoveryActions.size}")
            if (recoveryAction()) {
                println("✅ Recovery successful after strategy ${index + 1}")
                consecutiveFailures = 0
                Thread.sleep(5000) // Wait for app to stabilize
                return
            }
            Thread.sleep(3000)
        }

        println("❌ All recovery attempts failed")
    }

    fun resetFailureCount() {
        consecutiveFailures = 0
        println("✅ Failure count reset")
    }

    fun getFailureCount(): Int {
        return consecutiveFailures
    }
}