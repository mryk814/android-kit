plugins {
    id("com.android.library")
}

android {
    namespace = "com.mryk814.androidkit.network"
}

dependencies {
    api("com.squareup.okhttp3:okhttp:5.5.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("com.squareup.okhttp3:mockwebserver3:5.5.1")
}
