plugins {
    id("com.android.library")
    id("maven-publish")
}

android {
    namespace = "com.mryk814.androidkit.sync"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        minSdk = 26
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
            // OutboxPolicyTableTest が読む kotoba の okuri/status.tsv の写し。入力に入れて、写し直した時に再実行させる。
            val okuri = file("okuri")
            it.inputs.dir(okuri)
            it.systemProperty("okuri.dir", okuri.absolutePath)
        }
    }
}

// --- kotoba/okuri/status.tsv の写し ---------------------------------------------------
// 写すのは kotoba-copy（kotoba の README「送れなかった理由の分け方」）。ここは正本と同じかを見るだけ。
// 正本は private リポジトリなので gh の認証が要る（CI では kotoba-upstream.yml が読み取り用のトークンで流す）。
val okuriLocalTable = layout.projectDirectory.file("okuri/status.tsv")
val okuriUpstreamTable: Provider<String> = providers.exec {
    commandLine(
        "gh", "api", "-H", "Accept: application/vnd.github.raw",
        "repos/mryk814/kotoba/contents/okuri/status.tsv?ref=main",
    )
}.standardOutput.asText

tasks.register("checkOkuriUpstream") {
    group = "kotoba"
    description = "kotoba main の okuri/status.tsv と写し（okuri/status.tsv）が同じかを確かめる。gh の認証が要る。"
    val local = okuriLocalTable
    val upstream = okuriUpstreamTable
    doLast {
        if (local.asFile.readText().replace("\r\n", "\n") != upstream.get().replace("\r\n", "\n")) {
            throw GradleException(
                "kotoba の okuri/status.tsv が写しと違う。kotoba で `go run ./cmd/kotoba-copy -set okuri -to <android-kit>/core-sync/okuri` " +
                    "で写し直し、`./gradlew :core-sync:testDebugUnitTest` が示す行を OutboxPolicy で直す。",
            )
        }
        logger.lifecycle("okuri の写しは正本と同じ。")
    }
}

dependencies {
    api("androidx.work:work-runtime-ktx:2.12.0")

    testImplementation("junit:junit:4.13.2")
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
