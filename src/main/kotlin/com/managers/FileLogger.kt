package com.tiktokbot.managers

import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class FileLogger(private val context: String) {
    private val logFile = File("logs/log_${context}_${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"))}.txt")

    init { logFile.parentFile.mkdirs() }

    fun info(msg: String) = log("INFO", msg)
    fun warn(msg: String) = log("WARN", msg)
    fun error(msg: String) = log("ERROR", msg)
    fun success(msg: String) = log("SUCCESS", msg)

    private fun log(level: String, msg: String) {
        val time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))
        val entry = "[$time] [$level] $msg"
        println(entry)
        logFile.appendText(entry + "\n")
    }
}