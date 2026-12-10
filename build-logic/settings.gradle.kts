// アプリ側の Gradle プラグイン（Convention Plugin）。ライブラリ本体とは別のビルドにしてあり、
// 利用側は pluginManagement { includeBuild("../android-kit/build-logic") } か GitHub Packages から読む。
pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "build-logic"
