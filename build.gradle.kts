// AGP 9 は Kotlin を内蔵するため org.jetbrains.kotlin.android は適用しない。
plugins {
    id("com.android.library") version "9.3.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.20" apply false
}

val kitGroup = providers.gradleProperty("kitGroup").orElse("com.mryk814.androidkit").get()
val kitVersion = providers.gradleProperty("kitVersion").orElse("0.1.0-SNAPSHOT").get()

subprojects {
    group = kitGroup
    version = kitVersion
}
