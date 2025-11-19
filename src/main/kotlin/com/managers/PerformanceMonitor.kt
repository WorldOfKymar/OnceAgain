package com.tiktokbot.managers

class PerformanceMonitor {
    private val actionTimings = mutableMapOf<String, MutableList<Long>>()
    private val actionCounts = mutableMapOf<String, Int>()
    private val actionFailures = mutableMapOf<String, Int>()

    fun trackAction(actionName: String, block: () -> Boolean): Boolean {
        val startTime = System.currentTimeMillis()
        val result = block()
        val duration = System.currentTimeMillis() - startTime

        // Update timings
        actionTimings.getOrPut(actionName) { mutableListOf() }.add(duration)

        // Update counts
        actionCounts[actionName] = (actionCounts[actionName] ?: 0) + 1

        // Update failures
        if (!result) {
            actionFailures[actionName] = (actionFailures[actionName] ?: 0) + 1
        }

        // Log slow actions
        if (duration > 10000) {
            println("🐌 Slow action detected: $actionName took ${duration}ms")
        } else if (duration > 5000) {
            println("⚠️ Moderately slow action: $actionName took ${duration}ms")
        }

        return result
    }

    fun printPerformanceReport() {
        println("\n📊 === PERFORMANCE REPORT ===")
        println("Action".padEnd(25) + "Count".padEnd(8) + "Success".padEnd(10) + "Avg Time".padEnd(12) + "Max Time")
        println("-".repeat(65))

        actionCounts.keys.sorted().forEach { actionName ->
            val count = actionCounts[actionName] ?: 0
            val failures = actionFailures[actionName] ?: 0
            val successRate = if (count > 0) {
                String.format("%.1f%%", (count - failures) * 100.0 / count)
            } else "0%"

            val timings = actionTimings[actionName] ?: emptyList()
            val avgTime = if (timings.isNotEmpty()) timings.average().toLong() else 0
            val maxTime = timings.maxOrNull() ?: 0

            println(
                actionName.padEnd(25) +
                        count.toString().padEnd(8) +
                        successRate.padEnd(10) +
                        "${avgTime}ms".padEnd(12) +
                        "${maxTime}ms"
            )
        }
        println("=".repeat(65))
    }

    fun getSuccessRate(actionName: String): Double {
        val count = actionCounts[actionName] ?: 0
        val failures = actionFailures[actionName] ?: 0
        return if (count > 0) (count - failures) * 100.0 / count else 0.0
    }

    fun getAverageTime(actionName: String): Long {
        val timings = actionTimings[actionName] ?: return 0
        return timings.average().toLong()
    }

    fun reset() {
        actionTimings.clear()
        actionCounts.clear()
        actionFailures.clear()
        println("✅ Performance monitor reset")
    }
}