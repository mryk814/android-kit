// android-kit 自身のビルドだけが使う部品（タスクの型）。アプリ向けに配る build-logic とは別にしてある。
// apply(from = "*.gradle.kts") の台本プラグインは、doLast から台本の関数を呼ぶと configuration cache に
// 載らず、Android lint も台本を解析して落ちる（FAILURES.md 2026-12-13）。型のあるタスクはここに置く。
dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

rootProject.name = "buildSrc"
