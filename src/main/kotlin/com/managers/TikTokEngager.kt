package com.tiktokbot.managers

import io.appium.java_client.android.AndroidDriver
import io.appium.java_client.AppiumBy
import org.openqa.selenium.WebElement
import org.openqa.selenium.interactions.PointerInput
import org.openqa.selenium.interactions.Sequence
import org.openqa.selenium.Keys
import org.openqa.selenium.interactions.Actions
import org.openqa.selenium.support.ui.ExpectedConditions
import org.openqa.selenium.support.ui.WebDriverWait
import java.time.Duration

class TikTokEngager(
    private val driver: AndroidDriver,
    private val screenshotManager: ScreenshotManager,
    private val visionManager: VisionAPManager?,
    private val deviceManager: DeviceManager
) {

    private val wait = WebDriverWait(driver, Duration.ofSeconds(15))
    private val behaviorSimulator = HumanBehaviorSimulator()
    private var previousVideoInfo = ""

    fun navigateToForYouPage(): Boolean {
        try {
            println("🎯 Navigating to For You page...")

            val forYouSelectors = listOf(
                "//android.widget.TextView[@text='For You']",
                "//android.widget.TextView[contains(@text, 'For You')]",
                "//*[@content-desc='For You']",
                "//android.widget.HorizontalScrollView//android.widget.TextView[1]",
                "//android.widget.HorizontalScrollView//*[contains(@text, 'For You')]"
            )

            for (selector in forYouSelectors) {
                try {
                    val element = wait.until(ExpectedConditions.presenceOfElementLocated(AppiumBy.xpath(selector)))
                    if (element.isEnabled && element.isDisplayed) {
                        behaviorSimulator.randomDelay(0.5, 1.2)
                        element.click()
                        println("✓ Clicked For You tab using selector: $selector")
                        behaviorSimulator.randomDelay(3.0, 5.0)

                        // Vision verification
                        if (visionManager != null) {
                            val screenshot = screenshotManager.captureQuickScreenshot()
                            val isOnForYou = visionManager.containsText(screenshot, "For You") ||
                                    visionManager.containsText(screenshot, "Following")
                            if (isOnForYou) {
                                println("✓ Vision verified: Successfully on For You page")
                            } else {
                                println("⚠️ Vision check: Unable to verify For You page")
                            }
                        }

                        return true
                    }
                } catch (e: Exception) {
                    // Continue to next selector
                }
            }

            println("✗ Could not find For You tab")
            return false

        } catch (e: Exception) {
            println("✗ Error navigating to For You page: ${e.message}")
            return false
        }
    }

    fun likeCurrentVideo(): Boolean {
        try {
            println("❤️ Attempting to like current video...")

            val likeSelectors = listOf(
                "//*[contains(@resource-id, 'like')]",
                "//*[contains(@content-desc, 'Like')]",
                "//android.widget.ImageView[contains(@content-desc, 'Like')]",
                "//*[@resource-id='com.zhiliaoapp.musically:id/ayy']",
                "//*[contains(@content-desc, 'Add to favorites')]"
            )

            for (selector in likeSelectors) {
                try {
                    val likeButton = wait.until(ExpectedConditions.elementToBeClickable(AppiumBy.xpath(selector)))
                    if (likeButton.isEnabled && likeButton.isDisplayed) {
                        // Pre-action verification
                        val preScreenshot = if (visionManager != null) screenshotManager.captureQuickScreenshot() else ""

                        behaviorSimulator.randomDelay(0.3, 0.8)
                        likeButton.click()
                        println("✓ Liked video using selector: $selector")
                        behaviorSimulator.randomDelay(1.5, 2.5)

                        // Vision verification
                        if (visionManager != null && preScreenshot.isNotEmpty()) {
                            val postScreenshot = screenshotManager.captureQuickScreenshot()
                            val wasLiked = verifyLikeAction(preScreenshot, postScreenshot)
                            if (wasLiked) {
                                println("✓ Vision verified: Like action successful")
                            } else {
                                println("⚠️ Vision check: Unable to verify like action")
                            }
                        }

                        return true
                    }
                } catch (e: Exception) {
                    // Continue to next selector
                }
            }

            // Fallback to coordinate-based liking
            println("⚠️ Trying coordinate-based like fallback...")
            return likeCurrentVideoEnhanced()

        } catch (e: Exception) {
            println("✗ Error liking video: ${e.message}")
            return false
        }
    }

    fun likeCurrentVideoEnhanced(): Boolean {
        val coordinates = getLikeButtonCoordinates()
        return coordinates?.let { (x, y) ->
            try {
                tapAtCoordinates(x, y)
                println("✓ Liked video using coordinate fallback: ($x, $y)")
                behaviorSimulator.randomDelay(1.5, 2.5)
                true
            } catch (e: Exception) {
                println("✗ Coordinate-based like failed: ${e.message}")
                false
            }
        } ?: false
    }

    private fun getLikeButtonCoordinates(): Pair<Int, Int>? {
        val screenSize = driver.manage().window().size
        val potentialPositions = listOf(
            Pair((screenSize.width * 0.85).toInt(), (screenSize.height * 0.7).toInt()),
            Pair((screenSize.width * 0.9).toInt(), (screenSize.height * 0.6).toInt()),
            Pair((screenSize.width * 0.8).toInt(), (screenSize.height * 0.75).toInt())
        )

        // If we have vision manager, use it to find the like button
        if (visionManager != null) {
            val screenshot = screenshotManager.captureQuickScreenshot()
            val visionCoordinates = visionManager.findElementCoordinates(screenshot, "like")
            if (visionCoordinates != null) {
                println("✓ Vision found like button at: $visionCoordinates")
                return visionCoordinates
            }
        }

        return potentialPositions.firstOrNull()
    }

    private fun tapAtCoordinates(x: Int, y: Int) {
        val finger = PointerInput(PointerInput.Kind.TOUCH, "finger")
        val tap = Sequence(finger, 0)
            .addAction(finger.createPointerMove(Duration.ofMillis(0), PointerInput.Origin.viewport(), x, y))
            .addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()))
            .addAction(finger.createPointerMove(Duration.ofMillis(100), PointerInput.Origin.viewport(), x, y))
            .addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()))

        driver.perform(listOf(tap))
    }

    private fun verifyLikeAction(preScreenshot: String, postScreenshot: String): Boolean {
        val preText = visionManager!!.detectTextInImage(preScreenshot)
        val postText = visionManager.detectTextInImage(postScreenshot)

        return postText.any { it.contains("Liked", ignoreCase = true) } ||
                postText.any { it.contains("Favorite", ignoreCase = true) }
    }

    fun followCurrentCreator(): Boolean {
        try {
            println("👤 Attempting to follow current creator...")

            if (!behaviorSimulator.shouldPerformAction(0.3)) { // 30% base probability
                println("⏭️ Skipping follow (random decision)")
                return false
            }

            val followSelectors = listOf(
                "//*[contains(@resource-id, 'follow')]",
                "//android.widget.Button[contains(@text, 'Follow')]",
                "//*[@text='Follow']",
                "//android.widget.TextView[@text='Follow']",
                "//*[contains(@content-desc, 'Follow')]"
            )

            for (selector in followSelectors) {
                try {
                    val followButton = wait.until(ExpectedConditions.elementToBeClickable(AppiumBy.xpath(selector)))
                    if (followButton.isEnabled && followButton.isDisplayed) {
                        val buttonText = followButton.text
                        if (buttonText.contains("Follow", ignoreCase = true)) {
                            val preScreenshot = if (visionManager != null) screenshotManager.captureQuickScreenshot() else ""

                            behaviorSimulator.randomDelay(0.5, 1.5)
                            followButton.click()
                            println("✓ Followed creator using selector: $selector")
                            behaviorSimulator.randomDelay(1.5, 2.5)

                            // Vision verification
                            if (visionManager != null && preScreenshot.isNotEmpty()) {
                                val postScreenshot = screenshotManager.captureQuickScreenshot()
                                val wasFollowed = verifyFollowAction(preScreenshot, postScreenshot)
                                if (wasFollowed) {
                                    println("✓ Vision verified: Follow action successful")
                                } else {
                                    println("⚠️ Vision check: Unable to verify follow action")
                                }
                            }

                            return true
                        }
                    }
                } catch (e: Exception) {
                    // Continue to next selector
                }
            }

            println("⚠️ Could not find follow button or already following")
            return false

        } catch (e: Exception) {
            println("✗ Error following creator: ${e.message}")
            return false
        }
    }

    private fun verifyFollowAction(preScreenshot: String, postScreenshot: String): Boolean {
        val preText = visionManager!!.detectTextInImage(preScreenshot)
        val postText = visionManager.detectTextInImage(postScreenshot)

        return postText.any { it.contains("Following", ignoreCase = true) } &&
                !preText.any { it.contains("Following", ignoreCase = true) }
    }

    fun swipeToNextVideo(): Boolean {
        return swipeToNextVideoEnhanced()
    }

    fun swipeToNextVideoEnhanced(): Boolean {
        val screenSize = driver.manage().window().size
        previousVideoInfo = getCurrentVideoInfo()

        val swipeStrategies = listOf(
            // Standard swipe
            { performSwipe(
                startX = screenSize.width / 2,
                startY = (screenSize.height * 0.8).toInt(),
                endX = screenSize.width / 2,
                endY = (screenSize.height * 0.2).toInt(),
                durationMs = 600
            ) },
            // Longer, slower swipe
            { performSwipe(
                startX = screenSize.width / 2,
                startY = (screenSize.height * 0.85).toInt(),
                endX = screenSize.width / 2,
                endY = (screenSize.height * 0.15).toInt(),
                durationMs = 800
            ) },
            // Slightly curved swipe (more human-like)
            { performSwipe(
                startX = screenSize.width / 2,
                startY = (screenSize.height * 0.8).toInt(),
                endX = (screenSize.width / 2) + (50..150).random(),
                endY = (screenSize.height * 0.2).toInt(),
                durationMs = 700
            ) }
        )

        for (strategy in swipeStrategies) {
            if (strategy()) {
                behaviorSimulator.randomDelay(3.0, 5.0)
                if (isNewVideoLoaded()) {
                    println("✓ Swipe successful - new video loaded")
                    return true
                } else {
                    println("⚠️ Swipe executed but same video detected")
                }
            }
        }
        return false
    }

    private fun performSwipe(startX: Int, startY: Int, endX: Int, endY: Int, durationMs: Long): Boolean {
        return try {
            val finger = PointerInput(PointerInput.Kind.TOUCH, "finger")
            val swipe = Sequence(finger, 0)
                .addAction(finger.createPointerMove(Duration.ofMillis(0), PointerInput.Origin.viewport(), startX, startY))
                .addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()))
                .addAction(finger.createPointerMove(Duration.ofMillis(durationMs), PointerInput.Origin.viewport(), endX, endY))
                .addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()))

            driver.perform(listOf(swipe))
            true
        } catch (e: Exception) {
            println("✗ Swipe failed: ${e.message}")
            false
        }
    }

    private fun isNewVideoLoaded(): Boolean {
        val currentInfo = getCurrentVideoInfo()
        val isNewVideo = currentInfo != previousVideoInfo &&
                currentInfo != "Video info not available" &&
                currentInfo != "Error getting video info" &&
                isVideoPlaying()

        if (isNewVideo) {
            println("✓ New video detected: ${currentInfo.take(50)}...")
        } else {
            println("⚠️ Same video or no video detected")
        }

        return isNewVideo
    }

    fun commentOnVideo(comment: String): Boolean {
        return commentOnVideoEnhanced(comment)
    }

    fun commentOnVideoEnhanced(comment: String, maxRetries: Int = 2): Boolean {
        var attempts = 0
        while (attempts < maxRetries) {
            attempts++
            println("💬 Comment attempt $attempts/$maxRetries")

            try {
                if (!behaviorSimulator.shouldPerformAction(0.2)) { // 20% base probability
                    println("⏭️ Skipping comment (random decision)")
                    return false
                }

                if (!openCommentSection()) {
                    println("✗ Cannot open comments - may not be on video page")
                    return false
                }

                behaviorSimulator.randomDelay(2.0, 3.0)

                if (!enterCommentText(comment)) {
                    println("✗ Failed to enter comment text")
                    closeCommentSection()
                    continue
                }

                behaviorSimulator.randomDelay(1.0, 2.0)

                if (!postComment()) {
                    println("⚠️ Primary post failed, trying alternatives...")
                    if (!postCommentWithEnterKey()) {
                        closeCommentSection()
                        continue
                    }
                }

                behaviorSimulator.randomDelay(2.0, 3.0)
                closeCommentSection()
                println("✓ Comment posted successfully")
                return true

            } catch (e: Exception) {
                println("✗ Comment attempt $attempts failed: ${e.message}")
                closeCommentSection()
                behaviorSimulator.randomDelay(2.0, 3.0)
            }
        }
        return false
    }

    private fun openCommentSection(): Boolean {
        val commentButtonSelectors = listOf(
            "//*[contains(@resource-id, 'comment')]",
            "//*[contains(@content-desc, 'Comment')]",
            "//android.widget.ImageView[contains(@content-desc, 'Comment')]",
            "//*[contains(@resource-id, 'a5s')]",
            "//*[contains(@content-desc, 'comments')]"
        )

        for (selector in commentButtonSelectors) {
            try {
                println("🔍 Trying comment selector: $selector")
                val commentButton = wait.until(ExpectedConditions.elementToBeClickable(AppiumBy.xpath(selector)))
                if (commentButton.isEnabled && commentButton.isDisplayed) {
                    behaviorSimulator.randomDelay(0.5, 1.0)
                    commentButton.click()
                    println("✓ Opened comment section using selector: $selector")

                    // Vision verification
                    if (visionManager != null) {
                        behaviorSimulator.randomDelay(1.5, 2.5)
                        val screenshot = screenshotManager.captureQuickScreenshot()
                        val isCommentSectionOpen = visionManager.containsText(screenshot, "Add comment") ||
                                visionManager.containsText(screenshot, "Comment") ||
                                visionManager.containsText(screenshot, "Post")
                        if (isCommentSectionOpen) {
                            println("✓ Vision verified: Comment section opened successfully")
                        } else {
                            println("⚠️ Vision check: Comment section may not have opened")
                        }
                    }

                    return true
                }
            } catch (e: Exception) {
                // Continue to next selector
            }
        }
        return false
    }

    private fun enterCommentText(comment: String): Boolean {
        val commentInputSelectors = listOf(
            "//android.widget.EditText",
            "//*[@resource-id='com.zhiliaoapp.musically:id/bpu']",
            "//android.widget.MultiAutoCompleteTextView",
            "//*[contains(@resource-id, 'comment_input')]",
            "//*[contains(@text, 'Add comment')]",
            "//*[@content-desc='Add comment']"
        )

        for (inputSelector in commentInputSelectors) {
            try {
                println("🔍 Trying input selector: $inputSelector")
                val commentInput = wait.until(ExpectedConditions.presenceOfElementLocated(AppiumBy.xpath(inputSelector)))
                behaviorSimulator.randomDelay(0.3, 0.7)
                commentInput.click()
                behaviorSimulator.randomDelay(0.5, 1.0)

                // Clear any existing text and enter new comment
                commentInput.clear()
                behaviorSimulator.randomDelay(0.2, 0.5)

                // Type with human-like delays between characters
                for (char in comment) {
                    commentInput.sendKeys(char.toString())
                    if (behaviorSimulator.shouldPerformAction(0.1)) { // 10% chance of micro-delay
                        Thread.sleep((50..150).random().toLong())
                    }
                }

                println("✓ Comment text entered")

                // Vision verification
                if (visionManager != null) {
                    behaviorSimulator.randomDelay(0.5, 1.0)
                    val screenshot = screenshotManager.captureQuickScreenshot()
                    val textEntered = visionManager.containsText(screenshot, comment.take(10))
                    if (textEntered) {
                        println("✓ Vision verified: Comment text entered successfully")
                    } else {
                        println("⚠️ Vision check: Comment text may not have been entered")
                    }
                }

                return true
            } catch (e: Exception) {
                // Continue to next selector
            }
        }

        // Fallback to ADB text input
        println("⚠️ Trying ADB text input fallback...")
        return enterCommentViaAdb(comment)
    }

    private fun enterCommentViaAdb(comment: String): Boolean {
        return try {
            val escapedComment = comment.replace("'", "\\'")
            val output = deviceManager.executeAdbCommand(
                "shell", "input", "text", "'$escapedComment'"
            )
            println("✓ ADB text input attempted")
            behaviorSimulator.randomDelay(1.0, 2.0)
            true
        } catch (e: Exception) {
            println("✗ ADB text input failed: ${e.message}")
            false
        }
    }

    private fun postComment(): Boolean {
        val postSelectors = listOf(
            "//*[contains(@text, 'Post')]",
            "//android.widget.Button[contains(@text, 'Post')]",
            "//*[@resource-id='com.zhiliaoapp.musically:id/bq0']",
            "//*[contains(@resource-id, 'post')]",
            "//*[@content-desc='Post']"
        )

        for (postSelector in postSelectors) {
            try {
                println("🔍 Trying post selector: $postSelector")
                val postButton = wait.until(ExpectedConditions.elementToBeClickable(AppiumBy.xpath(postSelector)))
                if (postButton.isEnabled) {
                    behaviorSimulator.randomDelay(0.3, 0.7)
                    postButton.click()
                    println("✓ Post button clicked")
                    return true
                }
            } catch (e: Exception) {
                // Continue to next selector
            }
        }
        return false
    }

    private fun postCommentWithEnterKey(): Boolean {
        println("⚠️ Trying to post comment using Enter key...")
        try {
            val actions = Actions(driver)
            behaviorSimulator.randomDelay(0.2, 0.5)
            actions.sendKeys(Keys.ENTER).perform()
            println("✓ Sent Enter key using Actions")
            behaviorSimulator.randomDelay(1.0, 2.0)
            return true
        } catch (e: Exception) {
            println("✗ Enter key method failed: ${e.message}")
            return false
        }
    }

    private fun closeCommentSection() {
        try {
            val backSelectors = listOf(
                "//*[contains(@content-desc, 'Back')]",
                "//*[contains(@resource-id, 'back')]",
                "//android.widget.ImageButton"
            )

            for (selector in backSelectors) {
                try {
                    val backButton = driver.findElement(AppiumBy.xpath(selector))
                    if (backButton.isDisplayed) {
                        behaviorSimulator.randomDelay(0.3, 0.7)
                        backButton.click()
                        println("✓ Closed comment section using back button")
                        return
                    }
                } catch (e: Exception) {
                    // Continue to next selector
                }
            }

            driver.navigate().back()
            println("✓ Closed comment section using system back")

        } catch (e: Exception) {
            println("✗ Error closing comment section: ${e.message}")
        }
    }

    fun isVideoPlaying(): Boolean {
        return try {
            val videoIndicators = listOf(
                "//*[contains(@resource-id, 'player')]",
                "//*[contains(@class, 'VideoView')]",
                "//*[contains(@resource-id, 'progress')]",
                "//android.widget.ProgressBar",
                "//*[contains(@resource-id, 'video')]"
            )

            videoIndicators.any { selector ->
                try {
                    driver.findElement(AppiumBy.xpath(selector)).isDisplayed
                } catch (e: Exception) {
                    false
                }
            }
        } catch (e: Exception) {
            false
        }
    }

    fun getCurrentVideoInfo(): String {
        return try {
            val descriptionSelectors = listOf(
                "//*[contains(@resource-id, 'description')]",
                "//android.widget.TextView[contains(@resource-id, 'title')]",
                "//*[contains(@resource-id, 'caption')]"
            )

            for (selector in descriptionSelectors) {
                try {
                    val element = driver.findElement(AppiumBy.xpath(selector))
                    val text = element.text
                    if (!text.isNullOrBlank()) {
                        return text.take(100)
                    }
                } catch (e: Exception) {
                    // Continue
                }
            }
            "Video info not available"
        } catch (e: Exception) {
            "Error getting video info: ${e.message}"
        }
    }

    fun closeApp() {
        try {
            driver.quit()
            println("✓ Appium driver closed")
        } catch (e: Exception) {
            println("✗ Error closing driver: ${e.message}")
        }
    }
}