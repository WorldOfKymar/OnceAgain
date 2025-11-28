package com.tiktokbot.managers

import java.io.BufferedReader
import java.io.InputStreamReader

object EasyOCRHelper {
    private const val TEMP_SCREENSHOT = "C:\\keys\\temp_screenshot.png"

    data class TextResult(val found: Boolean, val text: String = "")

    fun detectText(): List<String> {
        val process = Runtime.getRuntime().exec(
            "python -c \"import easyocr, sys; reader = easyocr.Reader(['en'], gpu=False); " +
                    "result = reader.readtext('$TEMP_SCREENSHOT'); " +
                    "print([r[1] for r in result])\""
        )

        val reader = BufferedReader(InputStreamReader(process.inputStream))
        val output = reader.readText().trim()

        process.waitFor()
        return if (output.contains("[")) {
            output.removeSurrounding("[", "]")
                .split(",")
                .map { it.trim().removeSurrounding("'", "\"") }
                .filter { it.isNotBlank() }
        } else emptyList()
    }

    fun contains(target: String): Boolean {
        val texts = detectText()
        println("EasyOCR detected: $texts")
        return texts.any { it.contains(target, ignoreCase = true) }
    }
}