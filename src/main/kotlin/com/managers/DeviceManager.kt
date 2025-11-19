package com.tiktokbot.managers

import io.appium.java_client.android.AndroidDriver
import io.appium.java_client.android.options.UiAutomator2Options
import java.net.URL
import java.time.Duration

class DeviceManager(private val adbPath: String, private val deviceId: String) {

    fun getConnectedDevices(): List<String> {
        try {
            val process = ProcessBuilder(adbPath, "devices").start()
            val output = process.inputStream.bufferedReader().readText()
            val lines = output.split("\n")

            return lines
                .drop(1) // Skip the first line (header)
                .filter { it.contains("\tdevice") }
                .map { it.split("\t")[0].trim() }
                .filter { it.isNotBlank() }
        } catch (e: Exception) {
            println("✗ Error getting connected devices: ${e.message}")
            return emptyList()
        }
    }

    fun isDeviceConnected(): Boolean {
        return getConnectedDevices().contains(deviceId)
    }

    fun validateDeviceConnection(): Boolean {
        return try {
            val output = executeAdbCommand("shell", "getprop", "ro.build.version.sdk")
            output.isNotBlank().also {
                if (it) println("✓ Device connection validated (Android SDK: $output)")
            }
        } catch (e: Exception) {
            println("✗ Device connection failed: ${e.message}")
            false
        }
    }

    fun isAppRunning(packageName: String): Boolean {
        val output = executeAdbCommand("shell", "pidof", packageName)
        return output.isNotBlank().also {
            if (it) println("✓ App $packageName is running") else println("✗ App $packageName is not running")
        }
    }

    fun createAppiumDriver(appPackage: String = "com.zhiliaoapp.musically", appActivity: String = "com.ss.android.ugc.aweme.splash.SplashActivity"): AndroidDriver {
        val options = UiAutomator2Options()
            .setPlatformName("Android")
            .setUdid(deviceId)
            .setAutomationName("UiAutomator2")
            .setAppPackage(appPackage)
            .setAppActivity(appActivity)
            .setNoReset(true)
            .setFullReset(false)
            .setAutoGrantPermissions(false)
            .setNewCommandTimeout(Duration.ofSeconds(30))

        val appiumServerUrl = URL("http://127.0.0.1:4723")

        println("🚀 Creating Appium 10.0.0 driver for device: $deviceId")
        println("📱 App package: $appPackage")
        println("🎯 App activity: $appActivity")

        return AndroidDriver(appiumServerUrl, options)
    }

    fun executeAdbCommand(vararg commands: String): String {
        return try {
            val allCommands = mutableListOf(adbPath, "-s", deviceId)
            allCommands.addAll(commands)

            val process = ProcessBuilder(allCommands).start()
            val output = process.inputStream.bufferedReader().readText()
            val error = process.errorStream.bufferedReader().readText()

            if (error.isNotBlank()) {
                println("⚠️ ADB error: $error")
            }

            output.trim()
        } catch (e: Exception) {
            println("✗ ADB command failed: ${e.message}")
            ""
        }
    }

    fun bringAppToForeground(appPackage: String, appActivity: String): Boolean {
        return try {
            executeAdbCommand("shell", "am", "start", "-n", "$appPackage/$appActivity")
            println("✓ Brought $appPackage to foreground")
            true
        } catch (e: Exception) {
            println("✗ Failed to bring app to foreground: ${e.message}")
            false
        }
    }

    fun forceStopApp(packageName: String): Boolean {
        return try {
            executeAdbCommand("shell", "am", "force-stop", packageName)
            println("✓ Force stopped $packageName")
            true
        } catch (e: Exception) {
            println("✗ Failed to force stop app: ${e.message}")
            false
        }
    }
}