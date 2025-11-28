package com.tiktokbot.managers

import org.opencv.core.*
import org.opencv.imgcodecs.Imgcodecs
import org.opencv.imgproc.Imgproc
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.math.roundToInt

object ImageRecognizer {
    private const val TEMP_SCREENSHOT = "C:\\keys\\temp_screenshot.png"
    private const val THRESHOLD_SQDIFF = 0.22

    init {
        System.loadLibrary(Core.NATIVE_LIBRARY_NAME)
        System.setProperty("org.bytedeco.javacpp.logger.silent", "true")
    }

    data class Match(val found: Boolean, val x: Int = 0, val y: Int = 0)

    fun takeScreenshot(deviceId: String) {
        Runtime.getRuntime().exec("adb -s $deviceId shell screencap -p /sdcard/screen.png")
        Thread.sleep(600)
        Runtime.getRuntime().exec("adb -s $deviceId pull /sdcard/screen.png $TEMP_SCREENSHOT")
        Thread.sleep(600)
    }

    fun findTemplate(templateName: String): Match {
        val screenshot = Imgcodecs.imread(TEMP_SCREENSHOT)
        if (screenshot.empty()) return Match(false)

        val stream = ImageRecognizer::class.java.getResourceAsStream("/templates/$templateName")
            ?: return Match(false)
        val bytes = stream.readAllBytes()
        val template = Imgcodecs.imdecode(MatOfByte(*bytes), Imgcodecs.IMREAD_COLOR)
        if (template.empty()) return Match(false)

        val result = Mat()
        Imgproc.matchTemplate(screenshot, template, result, Imgproc.TM_SQDIFF_NORMED)
        val minMax = Core.minMaxLoc(result)

        println("Template '$templateName' SQDIFF score: ${"%.4f".format(minMax.minVal)}")

        return if (minMax.minVal <= THRESHOLD_SQDIFF) {
            val x = (minMax.minLoc.x + template.cols() / 2).roundToInt()
            val y = (minMax.minLoc.y + template.rows() / 2).roundToInt()
            Match(true, x, y)
        } else {
            Match(false)
        }
    }

    // EasyOCR text detection (fallback)
    fun containsText(target: String): Boolean {
        val process = Runtime.getRuntime().exec(
            "python -c \"import easyocr; reader = easyocr.Reader(['en'], gpu=False); " +
                    "result = reader.readtext('$TEMP_SCREENSHOT'); " +
                    "print(any('$target' in text for _, text, _ in result))\""
        )
        val output = process.inputStream.bufferedReader().readText().trim()
        process.waitFor()
        return output == "True"
    }

    fun tap(x: Int, y: Int, deviceId: String) {
        Runtime.getRuntime().exec("adb -s $deviceId shell input tap $x $y")
    }
}