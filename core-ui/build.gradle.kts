import ishou.CheckIshouResources
import ishou.GenerateIshouResources
import java.util.Properties

plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.plugin.compose")
    id("maven-publish")
}

android {
    namespace = "com.mryk814.androidkit.ui"
    // Compose BOM 2026.12.00（compose 1.13）が compileSdk 37.1 以上を求める。
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        minSdk = 26
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }

    testOptions {
        unitTests.all {
            // IshouTokensSyncTest が読む正本の写し。入力に入れて、写しが変わった時に再実行させる。
            val tokens = file("ishou/tokens.json")
            it.inputs.file(tokens)
            it.systemProperty("ishou.tokens", tokens.absolutePath)
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.12.00")

    api(composeBom)
    api("androidx.compose.material3:material3")
    api("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")

    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
}

// --- kotoba/ishou/tokens.json の写し -------------------------------------------------
// 正本は private リポジトリにあり、CI の GITHUB_TOKEN では読めない。正本との比較は手元の gh で行い、
// CI は写しと Kotlin の食い違い（IshouTokensSyncTest）だけを見る。
val ishouDir = layout.projectDirectory.dir("ishou")
val ishouLocalTokens = ishouDir.file("tokens.json")
val ishouUpstreamTokens: Provider<String> = providers.fileContents(ishouDir.file("upstream.properties")).asText
    .flatMap { text ->
        val source = Properties().apply { load(text.reader()) }
        val apiPath = "repos/${source.getProperty("repo")}/contents/${source.getProperty("path")}" +
            "?ref=${source.getProperty("ref")}"
        providers.exec {
            commandLine("gh", "api", "-H", "Accept: application/vnd.github.raw", apiPath)
        }.standardOutput.asText
    }

tasks.register("checkIshouTokensUpstream") {
    group = "ishou"
    description = "kotoba の正本と写し（ishou/tokens.json）が同じかを確かめる。gh の認証が要る。"
    val local = ishouLocalTokens
    val upstream = ishouUpstreamTokens
    doLast {
        val mine = local.asFile.readText().replace("\r\n", "\n")
        if (mine != upstream.get().replace("\r\n", "\n")) {
            throw GradleException(
                "kotoba の tokens.json が写しと違う。`./gradlew :core-ui:syncIshouTokens` で写し、" +
                    "`./gradlew :core-ui:testDebugUnitTest` が示す食い違いを Kotlin 側で直す。",
            )
        }
        logger.lifecycle("写しは正本と同じ。")
    }
}

// 色のリソースを写しから作る生成器と、古くなったら落とす確認（preBuild の前）。中身は buildSrc の ishou。
val ishouResDir = layout.projectDirectory.dir("src/main/res")

tasks.register<GenerateIshouResources>("generateIshouResources") {
    group = "ishou"
    description = "core-ui/ishou/tokens.json から res/values*/ishou_colors.xml を作り直す。"
    tokens.set(ishouLocalTokens)
    resDir.set(ishouResDir)
}

val checkIshouResources = tasks.register<CheckIshouResources>("checkIshouResources") {
    group = "ishou"
    description = "res/values*/ishou_colors.xml が core-ui/ishou/tokens.json から作った物と同じかを確かめる。"
    tokens.set(ishouLocalTokens)
    resDir.set(ishouResDir)
    stamp.set(layout.buildDirectory.file("ishou/check-resources.ok"))
}

// CI・publish・アプリの複合ビルドのどれでも、古いリソースのまま組み上げない。
tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(checkIshouResources) }

tasks.register("syncIshouTokens") {
    group = "ishou"
    description = "kotoba の正本から ishou/tokens.json を写し直す。gh の認証が要る。"
    val local = ishouLocalTokens
    val upstream = ishouUpstreamTokens
    doLast {
        local.asFile.writeText(upstream.get().replace("\r\n", "\n"))
        logger.lifecycle("写し直した。`git diff core-ui/ishou` で差を見て、testDebugUnitTest を通す。")
    }
}

afterEvaluate {
    publishing {
        publications {
            register<MavenPublication>("release") {
                groupId = project.group.toString()
                artifactId = project.name
                version = project.version.toString()
                from(components["release"])
            }
        }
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
}
