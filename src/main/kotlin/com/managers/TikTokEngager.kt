package com.tiktokbot.managers

import io.appium.java_client.android.AndroidDriver
import kotlin.random.Random

class TikTokEngager(
    private val driver: AndroidDriver,
    private val deviceManager: DeviceManager
) {
    private val fileLogger = FileLogger(deviceManager.toString())

    fun likeCurrentVideo(): Boolean {
        ImageRecognizer.takeScreenshot(deviceManager.toString())

        // 1. Google Vision API (text + object detection)
        val vision = GoogleVisionHelper.analyzeScreenshot()
        if (vision.hasLikeButton) {
            ImageRecognizer.tap(540, 1950, deviceManager.toString())  // your like coord
            fileLogger.success("Liked via Google Vision")
            return true
        }

        // 2. Your image templates (fallback)
        val imgMatch = ImageRecognizer.findTemplate("like_button_unliked.png")
        if (imgMatch.found) {
            ImageRecognizer.tap(imgMatch.x, imgMatch.y, deviceManager.toString())
            fileLogger.success("Liked via Image Template")
            return true
        }

        fileLogger.warn("Like failed")
        return false
    }

    fun followCurrentCreator(): Boolean {
        if (Random.nextDouble() >= 0.08) return false  // ~8% chance

        ImageRecognizer.takeScreenshot(deviceManager.toString())
        val vision = GoogleVisionHelper.analyzeScreenshot()

        if (vision.isFollowing) {
            fileLogger.info("Already following — skipping")
            return false
        }

        if (vision.hasFollowButton) {
            ImageRecognizer.tap(540, 400, deviceManager.toString())
            fileLogger.success("Followed via Google Vision")
            returnToForYou()
            return true
        }

        // Fallback to template
        val match = ImageRecognizer.findTemplate("follow_button.png")
        if (match.found) {
            ImageRecognizer.tap(match.x, match.y, deviceManager.toString())
            fileLogger.success("Followed via Image Template")
            returnToForYou()
            return true
        }

        return false
    }

    fun bookmarkCurrentVideo(): Boolean {
        if (Random.nextDouble() >= 0.05) return false  // ~5% chance

        ImageRecognizer.takeScreenshot(deviceManager.toString())
        val match = ImageRecognizer.findTemplate("bookmark_button.png")
        if (match.found) {
            ImageRecognizer.tap(match.x, match.y, deviceManager.toString())
            fileLogger.success("Bookmarked via Image")
            return true
        }
        return false
    }

    fun swipeToNextVideo() {
        HumanBehaviorSimulator.curvedSwipe(driver, deviceManager.toString())
        Thread.sleep(Random.nextLong(800, 2500))
    }

    private fun returnToForYou(): Boolean {
        ImageRecognizer.takeScreenshot(deviceManager.toString())
        val match = ImageRecognizer.findTemplate("back_button.png")
            ?: ImageRecognizer.findTemplate("home_tab.png")
        return if (match.found) {
            ImageRecognizer.tap(match.x, match.y, deviceManager.toString())
            Thread.sleep(3000)
            true
        } else {
            false
        }
    }
}