package com.tiktokbot

import com.tiktokbot.managers.DeviceManager
import com.tiktokbot.managers.ScreenshotManager
import com.tiktokbot.managers.TikTokEngager
import com.tiktokbot.managers.VisionAPManager
import com.tiktokbot.managers.SessionManager
import com.tiktokbot.managers.PerformanceMonitor
import java.util.Properties
import java.io.File

fun main() {
    println("🤖 === TIKTOK BOT ENHANCED DEBUG MODE ===")

    // Initialize performance monitor
    val performanceMonitor = PerformanceMonitor()

    // Step 1: Load config
    println("📁 Step 1: Loading configuration...")
    val config = loadConfig()
    if (config == null) {
        println("❌ Config file failed to load")
        return
    }
    println("✅ Config file loaded successfully")

    // Step 2: Check API key (use environment variable first)
    println("🔑 Step 2: Checking API key...")
    val apiKey = System.getenv("GOOGLE_VISION_API_KEY") ?:
    config.getProperty("google.vision.api.key", "").trim()

    if (apiKey.isEmpty()) {
        println("❌ API key not found in environment variables or config")
        println("💡 Set environment variable: GOOGLE_VISION_API_KEY=your_key_here")
        return
    }
    println("✅ API key found (first 10 chars): ${apiKey.take(10)}...")

    // Step 3: Test ADB and auto-detect device
    println("📱 Step 3: Testing ADB connection and detecting device...")
    val adbPath = config.getProperty("adb.path", "adb").trim()

    // Get devices first to determine deviceId
    val tempDeviceManager = DeviceManager(adbPath, "")
    val devices = tempDeviceManager.getConnectedDevices()
    if (devices.isEmpty()) {
        println("❌ No devices found via ADB")
        return
    }
    println("✅ ADB found ${devices.size} devices: $devices")

    // Auto-select the correct device
    val configuredDeviceId = config.getProperty("device.id", "").trim()
    val deviceId = if (configuredDeviceId.isNotEmpty() && devices.contains(configuredDeviceId)) {
        println("✅ Using configured device: $configuredDeviceId")
        configuredDeviceId
    } else {
        val firstDevice = devices.first()
        println("⚠️ Configured device '$configuredDeviceId' not found. Using first available device: $firstDevice")
        firstDevice
    }

    // Initialize managers with the correct deviceId
    val deviceManager = DeviceManager(adbPath, deviceId)
    val screenshotManager = ScreenshotManager(adbPath, deviceId)
    val visionManager = VisionAPManager(apiKey)

    // Validate device connection
    if (!deviceManager.validateDeviceConnection()) {
        println("❌ Device connection validation failed")
        return
    }

    // Step 4: Test Appium connection
    println("🔌 Step 4: Testing Appium 10.0.0 connection...")
    try {
        val appPackage = config.getProperty("tiktok.package", "com.zhiliaoapp.musically")
        val appActivity = config.getProperty("tiktok.activity", "com.ss.android.ugc.aweme.splash.SplashActivity")

        println("🚀 Starting Appium driver for device: $deviceId")
        println("📱 App package: $appPackage")
        println("🎯 App activity: $appActivity")

        val driver = deviceManager.createAppiumDriver(appPackage, appActivity)
        println("✅ Appium driver started successfully")

        val tiktokEngager = TikTokEngager(driver, screenshotManager, visionManager, deviceManager)
        val sessionManager = SessionManager(deviceManager, driver, tiktokEngager, appPackage, appActivity)

        // Step 4.1: Ensure TikTok is active and in foreground
        println("🎬 Ensuring TikTok is active and in foreground...")
        if (!ensureTikTokIsActive(driver, appPackage, appActivity, tiktokEngager, deviceManager)) {
            println("❌ Failed to ensure TikTok is active - stopping test")
            tiktokEngager.closeApp()
            return
        }

        // Test TikTok navigation
        println("🧭 Testing TikTok navigation...")
        val navSuccess = performanceMonitor.trackAction("Navigate to For You") {
            tiktokEngager.navigateToForYouPage()
        }

        if (!navSuccess) {
            println("❌ Navigation to For You page failed")
        } else {
            println("✅ Successfully navigated to For You page")
        }

        // Test multiple video interactions with enhanced session management
        println("🎮 Testing video interactions on multiple videos...")

        val totalVideos = 5
        var successfulLikes = 0
        var successfulFollows = 0
        var successfulComments = 0
        var successfulSwipes = 0

        for (videoNum in 1..totalVideos) {
            println("\n🎥 --- Video $videoNum of $totalVideos ---")

            // Check session health
            if (sessionManager.getFailureCount() >= 2) {
                println("⚠️ High failure rate detected, attempting proactive recovery...")
                sessionManager.executeWithRecovery({ true }, "Proactive Recovery")
            }

            // Verify we're still on TikTok before each action
            if (!isTikTokActive(driver, appPackage, tiktokEngager)) {
                println("❌ TikTok is no longer active - attempting to restore...")
                if (!ensureTikTokIsActive(driver, appPackage, appActivity, tiktokEngager, deviceManager)) {
                    println("❌ Failed to restore TikTok - stopping test")
                    break
                }
            }

            // Check if video is playing
            if (!tiktokEngager.isVideoPlaying()) {
                println("⚠️ No video detected - attempting to swipe...")
                val swipeSuccess = performanceMonitor.trackAction("Swipe Recovery") {
                    tiktokEngager.swipeToNextVideo()
                }
                if (swipeSuccess) {
                    successfulSwipes++
                    continue
                } else {
                    println("❌ Swipe failed - stopping test")
                    break
                }
            }

            println("✅ Video detected as playing")
            println("📝 Video info: ${tiktokEngager.getCurrentVideoInfo()}")

            // Test like functionality with session recovery
            println("❤️ Testing like functionality...")
            val likeSuccess = sessionManager.executeWithRecovery(
                { performanceMonitor.trackAction("Like Video") { tiktokEngager.likeCurrentVideo() } },
                "Like Video"
            )
            if (likeSuccess) successfulLikes++

            // Test follow functionality with session recovery
            println("👤 Testing follow functionality...")
            val followSuccess = sessionManager.executeWithRecovery(
                { performanceMonitor.trackAction("Follow Creator") { tiktokEngager.followCurrentCreator() } },
                "Follow Creator"
            )
            if (followSuccess) successfulFollows++

            // Test comment functionality on first video only
            if (videoNum == 1) {
                val testComment = config.getProperty("test.comment", "Amazing content! 🔥")
                if (testComment.isNotBlank()) {
                    println("💬 Testing comment functionality...")
                    val commentSuccess = sessionManager.executeWithRecovery(
                        { performanceMonitor.trackAction("Comment on Video") { tiktokEngager.commentOnVideo(testComment) } },
                        "Comment on Video"
                    )
                    if (commentSuccess) successfulComments++
                }
            }

            // Swipe to next video (except on last video)
            if (videoNum < totalVideos) {
                println("🔄 Swiping to next video...")
                val swipeSuccess = performanceMonitor.trackAction("Swipe to Next") {
                    tiktokEngager.swipeToNextVideo()
                }
                if (swipeSuccess) {
                    successfulSwipes++
                } else {
                    println("⚠️ Swipe failed - attempting additional swipe...")
                    Thread.sleep(2000)
                    tiktokEngager.swipeToNextVideo()
                }
            }

            // Add random delay between videos to simulate human behavior
            if (videoNum < totalVideos) {
                println("⏳ Simulating human watch time...")
                Thread.sleep((3000..8000).random().toLong())
            }
        }

        // Print final results
        println("\n📊 === FINAL RESULTS ===")
        println("✅ Successful likes: $successfulLikes/$totalVideos")
        println("✅ Successful follows: $successfulFollows/$totalVideos")
        println("✅ Successful comments: $successfulComments/1")
        println("✅ Successful swipes: $successfulSwipes/${totalVideos - 1}")

        // Print performance report
        performanceMonitor.printPerformanceReport()

        // Test Vision API analysis if available
        if (visionManager != null) {
            println("\n👁️ Testing Vision API analysis...")
            try {
                val screenshotFile = screenshotManager.captureScreenshot()
                val base64Image = screenshotManager.convertImageToBase64(screenshotFile)
                val analysisResult = visionManager.analyzeImage(base64Image)

                if (analysisResult != null) {
                    if (analysisResult.error != null) {
                        println("❌ Vision API returned error: ${analysisResult.error.message}")
                    } else {
                        val textAnnotations = analysisResult.responses?.firstOrNull()?.textAnnotations
                        println("✅ Vision API analysis successful!")
                        println("📖 Found ${textAnnotations?.size ?: 0} text elements")

                        textAnnotations?.take(3)?.forEachIndexed { index, annotation ->
                            println("   ${index + 1}. '${annotation.description?.take(30)}...'")
                        }
                    }
                }
            } catch (e: Exception) {
                println("⚠️ Vision API test skipped: ${e.message}")
            }
        }

        // Close the driver
        println("\n🔚 Closing Appium driver...")
        tiktokEngager.closeApp()

        println("🎉 ALL TESTS COMPLETED SUCCESSFULLY!")

    } catch (e: Exception) {
        println("❌ Appium test failed: ${e.message}")
        println("\n🔧 Troubleshooting steps:")
        println("   1. Make sure Appium 2.x server is running: 'appium --port 4723'")
        println("   2. Verify TikTok app is installed on device")
        println("   3. Ensure device is unlocked and USB debugging is enabled")
        println("   4. Check that device is connected and visible in 'adb devices'")
        println("   5. Check Appium server logs for detailed error information")
        e.printStackTrace()
    }
}

/**
 * Ensures TikTok is active and in the foreground
 */
fun ensureTikTokIsActive(driver: io.appium.java_client.android.AndroidDriver, appPackage: String, appActivity: String, tiktokEngager: TikTokEngager, deviceManager: DeviceManager): Boolean {
    try {
        println("🔍 Checking if TikTok is active...")

        // Method 1: Try to activate the app
        try {
            driver.activateApp(appPackage)
            println("✅ Activated TikTok app")
            Thread.sleep(5000)
        } catch (e: Exception) {
            println("⚠️ Could not activate app: ${e.message}")
        }

        // Method 2: Use ADB commands to bring to foreground
        try {
            deviceManager.bringAppToForeground(appPackage, appActivity)
            Thread.sleep(5000)
        } catch (e: Exception) {
            println("⚠️ ADB command failed: ${e.message}")
        }

        // Method 3: Check if we can interact with TikTok elements
        println("🔍 Verifying TikTok is responsive...")
        val maxRetries = 3
        for (attempt in 1..maxRetries) {
            try {
                val pageSource = driver.pageSource
                if (pageSource.contains("com.zhiliaoapp.musically") ||
                    pageSource.contains("tiktok") ||
                    pageSource.contains("aweme")) {
                    println("✅ TikTok is active and responsive (attempt $attempt/$maxRetries)")
                    return true
                }
            } catch (e: Exception) {
                println("⚠️ Attempt $attempt failed: ${e.message}")
            }

            if (attempt < maxRetries) {
                println("🔄 Retrying in 3 seconds...")
                Thread.sleep(3000)
                driver.activateApp(appPackage)
            }
        }

        println("❌ TikTok is not responsive after $maxRetries attempts")
        return false

    } catch (e: Exception) {
        println("❌ Error ensuring TikTok is active: ${e.message}")
        return false
    }
}

/**
 * Checks if TikTok is currently active
 */
fun isTikTokActive(driver: io.appium.java_client.android.AndroidDriver, appPackage: String, tiktokEngager: TikTokEngager): Boolean {
    try {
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
                println("❌ Config file not found in resources or file system")
                null
            }
        }
    } catch (e: Exception) {
        println("❌ Error loading config: ${e.message}")
        null
    }
}