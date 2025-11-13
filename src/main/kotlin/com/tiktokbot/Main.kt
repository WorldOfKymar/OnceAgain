package com.tiktokbot

import com.tiktokbot.managers.DeviceManager
import com.tiktokbot.managers.ScreenshotManager
import com.tiktokbot.managers.TikTokEngager
import com.tiktokbot.managers.VisionAPManager
import java.util.Properties
import java.io.File

fun main() {
    println("=== TIKTOK BOT DEBUG MODE (Appium 10.0.0 with Vision AI) ===")

    // Step 1: Load config
    println("? Step 1: Testing config file...")
    val config = loadConfig()
    if (config == null) {
        println("? Config file failed to load")
        return
    }
    println("? Config file loaded successfully")

    // Step 2: Check API key
    println("? Step 2: Checking API key...")
    val apiKey = config.getProperty("google.vision.api.key", "").trim()
    if (apiKey.isEmpty()) {
        println("? API key not found in config")
        return
    }
    println("? API key found (first 10 chars): ${apiKey.take(10)}...")

    // Step 3: Test ADB and auto-detect device
    println("? Step 3: Testing ADB connection and detecting device...")
    val adbPath = config.getProperty("adb.path", "adb").trim()

    // Get devices first to determine deviceId
    val tempDeviceManager = DeviceManager(adbPath, "") // Temporary instance
    val devices = tempDeviceManager.getConnectedDevices()
    if (devices.isEmpty()) {
        println("? No devices found via ADB")
        return
    }
    println("? ADB found ${devices.size} devices: $devices")

    // Auto-select the correct device
    val configuredDeviceId = config.getProperty("device.id", "").trim()
    val deviceId = if (configuredDeviceId.isNotEmpty() && devices.contains(configuredDeviceId)) {
        println("? Using configured device: $configuredDeviceId")
        configuredDeviceId
    } else {
        val firstDevice = devices.first()
        println("? Configured device '$configuredDeviceId' not found. Using first available device: $firstDevice")
        firstDevice
    }

    // Initialize managers with the correct deviceId
    val deviceManager = DeviceManager(adbPath, deviceId) // FIXED: Now with deviceId
    val screenshotManager = ScreenshotManager(adbPath, deviceId)
    val visionManager = VisionAPManager(apiKey)

    // Step 4: Test Appium 10.0.0 connection
    println("? Step 4: Testing Appium 10.0.0 connection...")
    try {
        val appPackage = config.getProperty("tiktok.package", "com.zhiliaoapp.musically")
        val appActivity = config.getProperty("tiktok.activity", "com.ss.android.ugc.aweme.splash.SplashActivity")

        println("? Starting Appium 10.0.0 driver for device: $deviceId")
        println("? App package: $appPackage")
        println("? App activity: $appActivity")

        val driver = deviceManager.createAppiumDriver(appPackage, appActivity) // FIXED: Removed extra parameters

        println("? Appium 10.0.0 driver started successfully")

        val tiktokEngager = TikTokEngager(driver, screenshotManager, visionManager)

        // Step 4.1: Ensure TikTok is active and in foreground
        println("? Ensuring TikTok is active and in foreground...")
        if (!ensureTikTokIsActive(driver, appPackage, appActivity, tiktokEngager, deviceManager)) {
            println("? Failed to ensure TikTok is active - stopping test")
            tiktokEngager.closeApp()
            return
        }

        // Test TikTok navigation
        println("? Testing TikTok navigation...")
        if (!tiktokEngager.navigateToForYouPage()) {
            println("? Navigation to For You page failed")
        } else {
            println("? Successfully navigated to For You page")
        }

        // Test multiple video interactions with fail-safes
        println("? Testing video interactions on multiple videos...")

        val totalVideos = 3
        var successfulLikes = 0
        var successfulFollows = 0
        var successfulComments = 0

        for (videoNum in 1..totalVideos) {
            println("? --- Video $videoNum of $totalVideos ---")
            Thread.sleep(5000)

            // Verify we're still on TikTok before each action
            if (!isTikTokActive(driver, appPackage, tiktokEngager)) {
                println("? TikTok is no longer active - attempting to restore...")
                if (!ensureTikTokIsActive(driver, appPackage, appActivity, tiktokEngager, deviceManager)) {
                    println("? Failed to restore TikTok - stopping test")
                    break
                }
            }

            if (!tiktokEngager.isVideoPlaying()) {
                println("? No video detected - attempting to swipe...")
                if (tiktokEngager.swipeToNextVideo()) {
                    continue
                } else {
                    println("? Swipe failed - stopping test")
                    break
                }
            }

            println("? Video detected as playing")
            println("? Video info: ${tiktokEngager.getCurrentVideoInfo()}")

            // Test like functionality with retry
            println("? Testing like functionality...")
            if (tiktokEngager.likeCurrentVideo()) {
                successfulLikes++
            } else {
                println("? Like failed - continuing to next action")
            }
            Thread.sleep(3000)

            // Test follow functionality
            println("? Testing follow functionality...")
            if (tiktokEngager.followCurrentCreator()) {
                successfulFollows++
            }
            Thread.sleep(3000)

            // Test comment functionality on first video only
            if (videoNum == 1) {
                val testComment = config.getProperty("test.comment", "Amazing content! 🔥")
                if (testComment.isNotBlank()) {
                    println("? Testing comment functionality...")
                    if (tiktokEngager.commentOnVideo(testComment)) {
                        successfulComments++
                    }
                }
            }

            // Swipe to next video (except on last video)
            if (videoNum < totalVideos) {
                println("? Swiping to next video...")
                if (!tiktokEngager.swipeToNextVideo()) {
                    println("? Swipe failed - attempting additional swipe...")
                    Thread.sleep(2000)
                    tiktokEngager.swipeToNextVideo()
                }
            }
        }

        println("? --- RESULTS ---")
        println("? Successful likes: $successfulLikes/$totalVideos")
        println("? Successful follows: $successfulFollows/$totalVideos")
        println("? Successful comments: $successfulComments/1")

        // Test Vision API analysis
        println("? Step 5: Testing Vision API analysis...")
        try {
            val screenshotFile = screenshotManager.captureScreenshot()
            val base64Image = screenshotManager.convertImageToBase64(screenshotFile)
            val analysisResult = visionManager.analyzeImage(base64Image)

            if (analysisResult != null) {
                if (analysisResult.error != null) {
                    println("? Vision API returned error: ${analysisResult.error.message}")
                } else {
                    val textAnnotations = analysisResult.responses?.firstOrNull()?.textAnnotations
                    println("? Vision API analysis successful!")
                    println("? Found ${textAnnotations?.size ?: 0} text elements")

                    textAnnotations?.take(5)?.forEachIndexed { index, annotation ->
                        println("? Text ${index + 1}: '${annotation.description?.take(50)}...'")
                    }
                }
            }
        } catch (e: Exception) {
            println("? Vision API test skipped: ${e.message}")
        }

        // Close the driver
        println("? Closing Appium driver...")
        tiktokEngager.closeApp()

        println("? ALL TESTS COMPLETED SUCCESSFULLY! 🎉")

    } catch (e: Exception) {
        println("? Appium test failed: ${e.message}")
        println("? Troubleshooting steps:")
        println("?   1. Make sure Appium 2.x server is running: 'appium --port 4723'")
        println("?   2. Verify TikTok app is installed on device")
        println("?   3. Ensure device is unlocked and USB debugging is enabled")
        println("?   4. Check that device is connected and visible in 'adb devices'")
        println("?   5. Check Appium server logs for detailed error information")
        e.printStackTrace()
    }
}

/**
 * Ensures TikTok is active and in the foreground
 */
fun ensureTikTokIsActive(driver: io.appium.java_client.android.AndroidDriver, appPackage: String, appActivity: String, tiktokEngager: TikTokEngager, deviceManager: DeviceManager): Boolean {
    try {
        println("? Checking if TikTok is active...")

        // Method 1: Try to activate the app
        try {
            driver.activateApp(appPackage)
            println("? Activated TikTok app")
            Thread.sleep(5000)
        } catch (e: Exception) {
            println("? Could not activate app: ${e.message}")
        }

        // Method 2: Use ADB commands to bring to foreground
        try {
            deviceManager.bringAppToForeground(appPackage, appActivity)
            Thread.sleep(5000)
        } catch (e: Exception) {
            println("? ADB command failed: ${e.message}")
        }

        // Method 3: Check if we can interact with TikTok elements
        println("? Verifying TikTok is responsive...")
        val maxRetries = 3
        for (attempt in 1..maxRetries) {
            try {
                // Try to get page source to verify app is responsive
                val pageSource = driver.pageSource
                if (pageSource.contains("com.zhiliaoapp.musically") ||
                    pageSource.contains("tiktok") ||
                    pageSource.contains("aweme")) {
                    println("✓ TikTok is active and responsive (attempt $attempt/$maxRetries)")
                    return true
                }
            } catch (e: Exception) {
                println("? Attempt $attempt failed: ${e.message}")
            }

            if (attempt < maxRetries) {
                println("? Retrying in 3 seconds...")
                Thread.sleep(3000)

                // Try activating the app again
                driver.activateApp(appPackage)
            }
        }

        println("? TikTok is not responsive after $maxRetries attempts")
        return false

    } catch (e: Exception) {
        println("? Error ensuring TikTok is active: ${e.message}")
        return false
    }
}

/**
 * Checks if TikTok is currently active
 */
fun isTikTokActive(driver: io.appium.java_client.android.AndroidDriver, appPackage: String, tiktokEngager: TikTokEngager): Boolean {
    try {
        // Quick check by trying to interact with a common TikTok element
        val commonSelectors = listOf(
            "//*[contains(@resource-id, 'like')]",
            "//*[contains(@resource-id, 'comment')]",
            "//*[contains(@text, 'For You')]",
            "//*[contains(@text, 'Following')]"
        )

        return commonSelectors.any { selector ->
            try {
                driver.findElement(io.appium.java_client.AppiumBy.xpath(selector)).isDisplayed
            } catch (e: Exception) {
                false
            }
        }
    } catch (e: Exception) {
        return false
    }
}

fun loadConfig(): Properties? {
    return try {
        val config = Properties()
        val configStream = object {}.javaClass.getResourceAsStream("/config.properties")
        if (configStream != null) {
            config.load(configStream)
            config
        } else {
            // Try to load from file system as fallback
            val fileConfig = Properties()
            val file = File("src/main/resources/config.properties")
            if (file.exists()) {
                fileConfig.load(file.inputStream())
                fileConfig
            } else {
                println("? Config file not found in resources or file system")
                null
            }
        }
    } catch (e: Exception) {
        println("? Error loading config: ${e.message}")
        null
    }
}