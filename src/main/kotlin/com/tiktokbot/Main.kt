package com.tiktokbot

import com.tiktokbot.managers.*
import kotlin.random.Random  // ← THIS WAS MISSING — THE ONLY ERROR

fun main() {
    println("=== TikTok Bot — FINAL VERSION ===")
    val deviceId = "RF8XA0N7JYR"

    val deviceManager = DeviceManager(deviceId)
    val driver = deviceManager.createDriver()

    val tiktokEngager = TikTokEngager(driver, deviceManager)

    while (true) {
        tiktokEngager.likeCurrentVideo()

        if (Random.nextDouble() < 0.08) tiktokEngager.followCurrentCreator()
        if (Random.nextDouble() < 0.05) tiktokEngager.bookmarkCurrentVideo()

        Thread.sleep(Random.nextLong(4000, 12000))
        tiktokEngager.swipeToNextVideo()
        Thread.sleep(Random.nextLong(800, 2500))
    }
}