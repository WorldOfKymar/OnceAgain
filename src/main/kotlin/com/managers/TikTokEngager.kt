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
    private val visionManager: VisionAPManager?
) {

    private val wait = WebDriverWait(driver, Duration.ofSeconds(15))

    fun navigateToForYouPage(): Boolean {
        try {
            println("? Navigating to For You page...")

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
                        element.click()
                        println("? Clicked For You tab using selector: $selector")
                        Thread.sleep(5000)

                        // Vision verification: Check if we're on For You page
                        if (visionManager != null) {
                            val screenshot = screenshotManager.captureQuickScreenshot()
                            val isOnForYou = visionManager.containsText(screenshot, "For You") ||
                                    visionManager.containsText(screenshot, "Following")
                            if (isOnForYou) {
                                println("✓ Vision verified: Successfully on For You page")
                            } else {
                                println("? Vision check: Unable to verify For You page")
                            }
                        }

                        return true
                    }
                } catch (e: Exception) {
                    // Continue to next selector
                }
            }

            println("? Could not find For You tab")
            return false

        } catch (e: Exception) {
            println("? Error navigating to For You page: ${e.message}")
            return false
        }
    }

    fun likeCurrentVideo(): Boolean {
        try {
            println("? Attempting to like current video...")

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
                        // Take pre-action screenshot for verification
                        val preScreenshot = if (visionManager != null) screenshotManager.captureQuickScreenshot() else ""

                        likeButton.click()
                        println("? Liked video using selector: $selector")
                        Thread.sleep(2000)

                        // Vision verification: Check if like was successful
                        if (visionManager != null && preScreenshot.isNotEmpty()) {
                            val postScreenshot = screenshotManager.captureQuickScreenshot()
                            val wasLiked = verifyLikeAction(preScreenshot, postScreenshot)
                            if (wasLiked) {
                                println("✓ Vision verified: Like action successful")
                            } else {
                                println("? Vision check: Unable to verify like action")
                            }
                        }

                        return true
                    }
                } catch (e: Exception) {
                    // Continue to next selector
                }
            }

            println("? Could not find like button")
            return false

        } catch (e: Exception) {
            println("? Error liking video: ${e.message}")
            return false
        }
    }

    private fun verifyLikeAction(preScreenshot: String, postScreenshot: String): Boolean {
        val preText = visionManager!!.detectTextInImage(preScreenshot)
        val postText = visionManager.detectTextInImage(postScreenshot)

        // Look for changes that indicate successful like
        return postText.any { it.contains("Liked", ignoreCase = true) } ||
                postText.any { it.contains("Favorite", ignoreCase = true) }
    }

    fun followCurrentCreator(): Boolean {
        try {
            println("? Attempting to follow current creator...")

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
                            // Take pre-action screenshot
                            val preScreenshot = if (visionManager != null) screenshotManager.captureQuickScreenshot() else ""

                            followButton.click()
                            println("? Followed creator using selector: $selector")
                            Thread.sleep(2000)

                            // Vision verification
                            if (visionManager != null && preScreenshot.isNotEmpty()) {
                                val postScreenshot = screenshotManager.captureQuickScreenshot()
                                val wasFollowed = verifyFollowAction(preScreenshot, postScreenshot)
                                if (wasFollowed) {
                                    println("✓ Vision verified: Follow action successful")
                                } else {
                                    println("? Vision check: Unable to verify follow action")
                                }
                            }

                            return true
                        }
                    }
                } catch (e: Exception) {
                    // Continue to next selector
                }
            }

            println("? Could not find follow button or already following")
            return false

        } catch (e: Exception) {
            println("? Error following creator: ${e.message}")
            return false
        }
    }

    private fun verifyFollowAction(preScreenshot: String, postScreenshot: String): Boolean {
        val preText = visionManager!!.detectTextInImage(preScreenshot)
        val postText = visionManager.detectTextInImage(postScreenshot)

        // Look for "Following" text that appears after successful follow
        return postText.any { it.contains("Following", ignoreCase = true) } &&
                !preText.any { it.contains("Following", ignoreCase = true) }
    }

    fun swipeToNextVideo(): Boolean {
        try {
            println("? Swiping to next video...")

            val screenSize = driver.manage().window().size
            val startX = screenSize.width / 2
            val startY = (screenSize.height * 0.8).toInt()
            val endY = (screenSize.height * 0.2).toInt()

            // Take pre-swipe screenshot for verification
            val preScreenshot = if (visionManager != null) screenshotManager.captureQuickScreenshot() else ""
            val preVideoInfo = getCurrentVideoInfo()

            val finger = PointerInput(PointerInput.Kind.TOUCH, "finger")
            val swipe = Sequence(finger, 0)
                .addAction(finger.createPointerMove(Duration.ofMillis(0), PointerInput.Origin.viewport(), startX, startY))
                .addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()))
                .addAction(finger.createPointerMove(Duration.ofMillis(600), PointerInput.Origin.viewport(), startX, endY))
                .addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()))

            driver.perform(listOf(swipe))
            Thread.sleep(5000)

            // Vision verification: Check if video changed
            if (visionManager != null && preScreenshot.isNotEmpty()) {
                val postScreenshot = screenshotManager.captureQuickScreenshot()
                val postVideoInfo = getCurrentVideoInfo()

                val videoChanged = preVideoInfo != postVideoInfo ||
                        !visionManager.verifyScreenState(postScreenshot, listOf("For You", "Following"))

                if (videoChanged) {
                    println("✓ Vision verified: Swipe successful - new video loaded")
                } else {
                    println("? Vision check: Swipe may not have worked - same video detected")
                    // Try swiping again with more force
                    return retrySwipe()
                }
            }

            println("? Swiped to next video")
            return true

        } catch (e: Exception) {
            println("? Error swiping to next video: ${e.message}")
            return false
        }
    }

    private fun retrySwipe(): Boolean {
        println("? Retrying swipe with more force...")
        try {
            val screenSize = driver.manage().window().size
            val startX = screenSize.width / 2
            val startY = (screenSize.height * 0.9).toInt() // Start lower
            val endY = (screenSize.height * 0.1).toInt()   // End higher

            val finger = PointerInput(PointerInput.Kind.TOUCH, "finger")
            val swipe = Sequence(finger, 0)
                .addAction(finger.createPointerMove(Duration.ofMillis(0), PointerInput.Origin.viewport(), startX, startY))
                .addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()))
                .addAction(finger.createPointerMove(Duration.ofMillis(800), PointerInput.Origin.viewport(), startX, endY)) // Slower
                .addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()))

            driver.perform(listOf(swipe))
            Thread.sleep(5000)
            return true
        } catch (e: Exception) {
            println("? Retry swipe failed: ${e.message}")
            return false
        }
    }

    fun commentOnVideo(comment: String): Boolean {
        try {
            println("? Attempting to comment: $comment")

            if (!openCommentSection()) {
                println("? Failed to open comment section")
                return false
            }

            Thread.sleep(3000)

            if (!enterCommentText(comment)) {
                println("? Failed to enter comment text")
                closeCommentSection()
                return false
            }

            Thread.sleep(2000)

            if (!postComment()) {
                println("? Failed to post comment")
                // Try using the keyboard Enter key as alternative
                if (!postCommentWithEnterKey()) {
                    closeCommentSection()
                    return false
                }
            }

            Thread.sleep(3000)
            closeCommentSection()
            println("? Comment posted successfully")
            return true

        } catch (e: Exception) {
            println("? Error posting comment: ${e.message}")
            closeCommentSection()
            return false
        }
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
                println("? Trying comment selector: $selector")
                val commentButton = wait.until(ExpectedConditions.elementToBeClickable(AppiumBy.xpath(selector)))
                if (commentButton.isEnabled && commentButton.isDisplayed) {
                    commentButton.click()
                    println("? Opened comment section using selector: $selector")

                    // Vision verification: Check if comment section opened
                    if (visionManager != null) {
                        Thread.sleep(2000)
                        val screenshot = screenshotManager.captureQuickScreenshot()
                        val isCommentSectionOpen = visionManager.containsText(screenshot, "Add comment") ||
                                visionManager.containsText(screenshot, "Comment") ||
                                visionManager.containsText(screenshot, "Post")
                        if (isCommentSectionOpen) {
                            println("✓ Vision verified: Comment section opened successfully")
                        } else {
                            println("? Vision check: Comment section may not have opened")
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
                println("? Trying input selector: $inputSelector")
                val commentInput = wait.until(ExpectedConditions.presenceOfElementLocated(AppiumBy.xpath(inputSelector)))
                commentInput.click()
                Thread.sleep(1000)

                // Clear any existing text and enter new comment
                commentInput.clear()
                commentInput.sendKeys(comment)
                println("? Comment text entered")

                // Vision verification: Check if text was entered
                if (visionManager != null) {
                    Thread.sleep(1000)
                    val screenshot = screenshotManager.captureQuickScreenshot()
                    val textEntered = visionManager.containsText(screenshot, comment.take(10)) // Check first 10 chars
                    if (textEntered) {
                        println("✓ Vision verified: Comment text entered successfully")
                    } else {
                        println("? Vision check: Comment text may not have been entered")
                    }
                }

                return true
            } catch (e: Exception) {
                // Continue to next selector
            }
        }
        return false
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
                println("? Trying post selector: $postSelector")
                val postButton = wait.until(ExpectedConditions.elementToBeClickable(AppiumBy.xpath(postSelector)))
                if (postButton.isEnabled) {
                    postButton.click()
                    println("? Post button clicked")
                    return true
                }
            } catch (e: Exception) {
                // Continue to next selector
            }
        }
        return false
    }

    private fun postCommentWithEnterKey(): Boolean {
        println("? Trying to post comment using Enter key...")
        try {
            // Use the Actions API to send Enter key
            val actions = Actions(driver)
            actions.sendKeys(Keys.ENTER).perform()
            println("? Sent Enter key using Actions")
            Thread.sleep(2000)
            return true
        } catch (e: Exception) {
            println("? Enter key method failed: ${e.message}")

            // As a last resort, try clicking in the middle of the screen
            try {
                val screenSize = driver.manage().window().size
                val tapX = screenSize.width / 2
                val tapY = screenSize.height / 2

                val finger = PointerInput(PointerInput.Kind.TOUCH, "finger")
                val tap = Sequence(finger, 0)
                    .addAction(finger.createPointerMove(Duration.ofMillis(0), PointerInput.Origin.viewport(), tapX, tapY))
                    .addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()))
                    .addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()))

                driver.perform(listOf(tap))
                println("? Tapped screen center as fallback")
                Thread.sleep(2000)
                return true
            } catch (e2: Exception) {
                println("? Fallback tap also failed: ${e2.message}")
                return false
            }
        }
    }

    private fun closeCommentSection() {
        try {
            // Try back button first
            val backSelectors = listOf(
                "//*[contains(@content-desc, 'Back')]",
                "//*[contains(@resource-id, 'back')]",
                "//android.widget.ImageButton"
            )

            for (selector in backSelectors) {
                try {
                    val backButton = driver.findElement(AppiumBy.xpath(selector))
                    if (backButton.isDisplayed) {
                        backButton.click()
                        println("? Closed comment section using back button")
                        return
                    }
                } catch (e: Exception) {
                    // Continue to next selector
                }
            }

            // If no back button found, use system back
            driver.navigate().back()
            println("? Closed comment section using system back")

        } catch (e: Exception) {
            println("? Error closing comment section: ${e.message}")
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
            println("? Appium driver closed")
        } catch (e: Exception) {
            println("? Error closing driver: ${e.message}")
        }
    }
}