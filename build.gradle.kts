plugins {
    id("com.android.application") version "8.11.1" apply false
    id("org.jetbrains.kotlin.android") version "2.2.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.21" apply false
    // KSP genera el código de Room.
    id("com.google.devtools.ksp") version "2.2.21-2.0.4" apply false
}
