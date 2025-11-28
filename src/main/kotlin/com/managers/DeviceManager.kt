package com.tiktokbot.managers

import io.appium.java_client.android.AndroidDriver
import io.appium.java_client.android.options.UiAutomator2Options
import java.io.File
import java.net.URL
import java.time.Duration

class DeviceManager(private val deviceId: String) {
    private val fileLogger = FileLogger(deviceId)
    private val tiktokPackage = "com.zhiliaoapp.musically"  // Regular TikTok
    private val tiktokActivity = "com.ss.android.ugc.aweme.main.MainActivity"  // Full absolute path

    private fun getRandomProxy(): String {
        val file = File("C:\\keys\\proxies.txt")
        if (!file.exists()) return ""
        val lines = file.readLines().filter { it.isNotBlank() && it.contains(":") }
        return if (lines.isEmpty()) "" else lines.random()
    }

    private fun setProxy(proxy: String) {
        if (proxy.isBlank()) return
        val parts = proxy.split(":")
        val host = parts[0]
        val port = parts[1]
        val userPass = if (parts.size >= 4) "${parts[2]}:${parts[3]}@" else ""
        val full = "$userPass$host:$port"
        Runtime.getRuntime().exec("adb -s $deviceId shell settings put global http_proxy $full")
        Thread.sleep(2000)
        fileLogger.success("Proxy set: $proxy")
    }

    fun createDriver(): AndroidDriver {
        val proxy = getRandomProxy()
        setProxy(proxy)

        val options = UiAutomator2Options()
            .setPlatformName("Android")
            .setUdid(deviceId)
            .setAutomationName("UiAutomator2")
            .setAppPackage(tiktokPackage)
            .setAppActivity(tiktokActivity)
            .setNoReset(true)
            .setFullReset(false)
            .setNewCommandTimeout(Duration.ofSeconds(300))

        val driver = AndroidDriver(URL("http://127.0.0.1:4723"), options)

        fileLogger.info("Opening regular TikTok...")
        try {
            driver.activateApp(tiktokPackage)
            Thread.sleep(8000)
        } catch (e: Exception) {
            driver.terminateApp(tiktokPackage)
            Thread.sleep(2000)
            driver.activateApp(tiktokPackage)
            Thread.sleep(10000)
        }

        fileLogger.success("Regular TikTok opened (proxy: ${proxy.ifBlank { "none" }})")
        return driver
    }
}