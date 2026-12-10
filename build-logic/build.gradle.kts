plugins {
    `kotlin-dsl`
    `maven-publish`
}

group = providers.gradleProperty("kitGroup").orElse("com.mryk814.androidkit").get()
version = providers.gradleProperty("kitVersion").orElse("0.1.0-SNAPSHOT").get()

// ツールチェーンは指定しない（PC に JDK 17 が無くても、Gradle を動かしている JDK で 17 向けに出す）。
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // AGP 本体ではなく公開 API だけに依存する。AGP の版は利用側アプリが決める。
    compileOnly("com.android.tools.build:gradle-api:9.3.1")

    testImplementation("junit:junit:4.13.2")
}

gradlePlugin {
    plugins {
        register("releaseSigning") {
            id = "com.mryk814.androidkit.release-signing"
            implementationClass = "com.mryk814.androidkit.gradle.ReleaseSigningPlugin"
        }
    }
}

publishing {
    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/mryk814/android-kit")
            credentials {
                username = System.getenv("GITHUB_ACTOR") ?: findProperty("gpr.user")?.toString() ?: ""
                password = System.getenv("GITHUB_TOKEN") ?: findProperty("gpr.key")?.toString() ?: ""
            }
        }
    }
}
