fun main() {
    val apiKey = System.getenv("GOOGLE_VISION_API_KEY")

    if (apiKey != null) {
        println("✅ SUCCESS: Environment variable found!")
        println("📱 API Key (first 10 chars): ${apiKey.take(10)}...")
        println("🔒 Key length: ${apiKey.length} characters")

        // Test if it looks like a valid Google API key
        if (apiKey.startsWith("AIza")) {
            println("🎯 Key format appears correct (starts with 'AIza')")
        } else {
            println("⚠️ Key format might be incorrect")
        }
    } else {
        println("❌ FAILED: GOOGLE_VISION_API_KEY not found")
        println("\n💡 Troubleshooting steps:")
        println("1. Restart IntelliJ completely")
        println("2. Make sure you set it in User variables, not System variables")
        println("3. Check for typos in the variable name")
    }
}