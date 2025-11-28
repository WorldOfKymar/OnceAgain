plugins {
    kotlin("jvm") version "1.9.20"
    application
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))  // ← FORCES JDK 21
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("io.appium:java-client:10.0.0")
    implementation("org.seleniumhq.selenium:selenium-java:4.20.0")
    implementation("org.json:json:20240303")
    implementation("org.openpnp:opencv:4.9.0-0")
    implementation("software.amazon.awssdk:rekognition:2.25.32")
    implementation("software.amazon.awssdk:auth:2.25.32")
    implementation("com.google.cloud:google-cloud-vision:3.15.0")
}

application {
    mainClass.set("MainKt")
}