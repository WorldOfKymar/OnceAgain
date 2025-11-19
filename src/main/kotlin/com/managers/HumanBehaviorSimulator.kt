package com.tiktokbot.managers

import kotlin.random.Random

class HumanBehaviorSimulator {

    fun randomDelay(minSeconds: Double, maxSeconds: Double) {
        val delayMs = ((minSeconds * 1000).toLong()..(maxSeconds * 1000).toLong()).random()
        Thread.sleep(delayMs)
    }

    fun randomScrollVariation(): Double {
        return (70..130).random() / 100.0
    }

    fun shouldPerformAction(baseProbability: Double): Boolean {
        val variation = (-0.2..0.2).random()
        val adjustedProbability = (baseProbability + variation).coerceIn(0.0, 1.0)
        return Random.nextDouble() < adjustedProbability
    }

    fun getRandomMicroDelay(): Long {
        return (50..300).random().toLong()
    }

    fun simulateHumanReactionTime() {
        randomDelay(0.1, 0.5)
    }

    fun getRandomSwipeDuration(): Long {
        return (400..900).random()
    }
}