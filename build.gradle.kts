plugins {
    kotlin("jvm") version "1.9.24"
    application
}

group = "com.tiktokbot"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(kotlin("test"))

    // Jackson for JSON - Latest versions
    implementation("com.fasterxml.jackson.core:jackson-core:2.17.2")
    implementation("com.fasterxml.jackson.core:jackson-databind:2.17.2")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin:2.17.2")

    // HTTP client
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Appium & Selenium - Latest versions
    implementation("io.appium:java-client:10.0.0")
    implementation("org.seleniumhq.selenium:selenium-java:4.35.0")
    implementation("io.github.bonigarcia:webdrivermanager:5.9.2")
}

tasks.test {
    useJUnitPlatform()
}

kotlin {
    jvmToolchain(17)
}

application {
    mainClass.set("com.tiktokbot.MainKt")
}