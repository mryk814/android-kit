import java.security.MessageDigest

plugins {
    id("com.android.library")
}

android {
    namespace = "com.mryk814.androidkit.sync"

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
// 正本は private リポジトリなので gh の認証が要る。写し直しはルートの :syncKotoba、照合は
// :checkKotobaUpstream が行う（CI では kotoba-upstream.yml が読み取り用のトークンで流す）。
val okuriDir = layout.projectDirectory.dir("okuri")
val okuriLocalTable = okuriDir.file("status.tsv")
val okuriUpstreamTable: Provider<String> = providers.exec {
    commandLine(
        "gh", "api", "-H", "Accept: application/vnd.github.raw",
        "repos/mryk814/kotoba/contents/okuri/status.tsv?ref=main",
    )
}.standardOutput.asText
val okuriUpstreamCommit: Provider<String> = providers.exec {
    commandLine("gh", "api", "repos/mryk814/kotoba/commits/main", "--jq", ".sha")
}.standardOutput.asText

tasks.register("syncOkuri") {
    group = "kotoba"
    description = "kotoba main の okuri/status.tsv を写し直し、MANIFEST を更新する。gh の認証が要る。:syncKotoba が呼ぶ。"
    val local = okuriLocalTable
    val upstream = okuriUpstreamTable
    val commit = okuriUpstreamCommit
    doLast {
        val bytes = upstream.get().replace("\r\n", "\n").toByteArray(Charsets.UTF_8)
        val sha = MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }
        local.asFile.writeBytes(bytes)
        okuriDir.file("MANIFEST").asFile.writeText(
            buildString {
                append("# kotoba の送れなかった理由の分け方の表の写し。ここで直さず、kotoba の okuri/ で直してから ")
                append("./gradlew --no-configuration-cache :syncKotoba で写し直す\n")
                append("set\tokuri\n")
                append("commit\t").append(commit.get().trim()).append("\n")
                append("file\tstatus.tsv\t").append(sha).append("\n")
            },
        )
        logger.lifecycle("okuri の写しを写し直した。`git diff core-sync/okuri` で差を見て、testDebugUnitTest を通す。")
    }
}

tasks.register("checkOkuriUpstream") {
    group = "kotoba"
    description = "kotoba main の okuri/status.tsv と写し（okuri/status.tsv）が同じかを確かめる。gh の認証が要る。:checkKotobaUpstream が呼ぶ。"
    val local = okuriLocalTable
    val upstream = okuriUpstreamTable
    doLast {
        if (local.asFile.readText().replace("\r\n", "\n") != upstream.get().replace("\r\n", "\n")) {
            throw GradleException(
                "kotoba の okuri/status.tsv が写しと違う。`./gradlew --no-configuration-cache :syncKotoba` で写し直し、" +
                    "`./gradlew --configuration-cache testDebugUnitTest` が示す行を OutboxPolicy で直す。",
            )
        }
        logger.lifecycle("okuri の写しは正本と同じ。")
    }
}

dependencies {
    api("androidx.work:work-runtime-ktx:2.12.0")

    testImplementation("junit:junit:4.13.2")
}
