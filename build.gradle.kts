plugins {
    // AGP (Android Gradle Plugin) का लेटेस्ट वर्ज़न
    id("com.android.application") version "8.13.0" apply false
    
    // Kotlin का लेटेस्ट वर्ज़न 
    id("org.jetbrains.kotlin.android") version "2.1.0" apply false
    
    // 🔥 THE GAME CHANGER: नया Compose Compiler Plugin (अब extension version की ज़रूरत नहीं!)
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.0" apply false 
}
