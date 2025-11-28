package com.tiktokbot.managers

import io.appium.java_client.android.AndroidDriver
import kotlin.math.*
import kotlin.random.Random

object HumanBehaviorSimulator {

    // Custom normal distribution (Box-Muller transform) — works on all Kotlin
    private var haveNextGaussian = false
    private var nextGaussianValue = 0.0

    private fun nextGaussian(mean: Double, stdDev: Double): Double {
        if (haveNextGaussian) {
            haveNextGaussian = false
            return nextGaussianValue * stdDev + mean
        }

        var v1: Double
        var v2: Double
        var s: Double
        do {
            v1 = 2 * Random.nextDouble() - 1
            v2 = 2 * Random.nextDouble() - 1
            s = v1 * v1 + v2 * v2
        } while (s >= 1 || s == 0.0)

        val multiplier = sqrt(-2 * ln(s) / s)
        nextGaussianValue = v2 * multiplier
        haveNextGaussian = true
        return v1 * multiplier * stdDev + mean
    }

    fun getWatchTimeMs(): Long {
        val time = nextGaussian(22000.0, 9000.0).toLong()
        return time.coerceIn(8000L, 45000L)
    }

    fun shouldRandomTap(): Boolean = Random.nextDouble() < 0.025
    fun shouldScrollBack(): Boolean = Random.nextDouble() < 0.035

    fun curvedSwipe(driver: AndroidDriver, deviceId: String) {
        val size = driver.manage().window().size
        val startX = (size.width * 0.5).toInt()
        val startY = (size.height * 0.78).toInt()
        val endY = (size.height * 0.15).toInt()

        val cp1x = startX + Random.nextInt(-250, 250)
        val cp1y = startY - Random.nextInt(200, 600)
        val cp2x = startX + Random.nextInt(-250, 250)
        val cp2y = endY + Random.nextInt(100, 400)

        val steps = 35
        var prevX = startX.toDouble()
        var prevY = startY.toDouble()

        for (i in 1..steps) {
            val t = i.toDouble() / steps
            val x = (1 - t).pow(3) * startX +
                    3 * (1 - t).pow(2) * t * cp1x +
                    3 * (1 - t) * t.pow(2) * cp2x +
                    t.pow(3) * startX

            val y = (1 - t).pow(3) * startY +
                    3 * (1 - t).pow(2) * t * cp1y +
                    3 * (1 - t) * t.pow(2) * cp2y +
                    t.pow(3) * endY

            val dx = (x - prevX).toInt()
            val dy = (y - prevY).toInt()
            if (dx != 0 || dy != 0) {
                Runtime.getRuntime().exec("adb -s $deviceId shell input swipe ${prevX.toInt()} ${prevY.toInt()} ${x.toInt()} ${y.toInt()} 40")
            }
            prevX = x
            prevY = y
            Thread.sleep(Random.nextLong(15, 45))
        }
    }
}