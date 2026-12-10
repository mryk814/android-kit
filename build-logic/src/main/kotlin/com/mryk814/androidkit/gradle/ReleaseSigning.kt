package com.mryk814.androidkit.gradle

import java.io.File

/**
 * リリース署名の値をどこから読むかの決まり（全アプリで 1 つ）。
 *
 * 値は Gradle プロパティ `androidkit.signing.<app>.<項目>` だけから読む。置き場所は Gradle が決める
 * 3 通りのどれでもよい：`~/.gradle/gradle.properties`（手元の PC）、`-P`（一回だけ）、
 * 環境変数 `ORG_GRADLE_PROJECT_androidkit.signing.<app>.<項目>`（CI）。
 * 読み口を Gradle プロパティ 1 つに絞り、keystore.properties や独自の環境変数名は読まない。
 */
object ReleaseSigning {
    const val PREFIX = "androidkit.signing"

    enum class Item(val key: String) {
        STORE_FILE("storeFile"),
        STORE_PASSWORD("storePassword"),
        KEY_ALIAS("keyAlias"),
        KEY_PASSWORD("keyPassword"),
    }

    private val appPattern = Regex("[a-z][a-z0-9-]*")

    fun propertyName(app: String, item: Item): String = "$PREFIX.$app.${item.key}"

    sealed interface Resolution {
        /** 4 項目そろった。パスワードを含むので toString には出さない。 */
        class Complete(
            val storeFile: File,
            val storePassword: String,
            val keyAlias: String,
            val keyPassword: String,
        ) : Resolution {
            override fun toString(): String = "Complete(storeFile=$storeFile, keyAlias=$keyAlias)"
        }

        /** 足りない項目がある。値は持たず、足りないプロパティ名だけを持つ。 */
        data class Missing(val propertyNames: List<String>) : Resolution
    }

    /**
     * @param lookup Gradle プロパティ名から値を返す（無ければ null）
     * @param baseDir storeFile が相対パスの時の起点（ルートプロジェクトのディレクトリ）
     * @param homeDir storeFile の先頭 `~/` を置き換える先
     */
    fun resolve(
        app: String,
        lookup: (String) -> String?,
        baseDir: File,
        homeDir: File = File(System.getProperty("user.home")),
    ): Resolution {
        require(appPattern.matches(app)) {
            "app は英小文字・数字・ハイフンで書く（例: \"awai\"）。今の値: \"$app\""
        }
        val values = Item.entries.associateWith { item ->
            lookup(propertyName(app, item))?.trim()?.takeIf { it.isNotEmpty() }
        }
        val missing = values.filterValues { it == null }.keys.map { propertyName(app, it) }
        if (missing.isNotEmpty()) return Resolution.Missing(missing)

        val rawPath = values.getValue(Item.STORE_FILE)!!
        val storeFile = when {
            rawPath == "~" -> homeDir
            rawPath.startsWith("~/") || rawPath.startsWith("~\\") -> File(homeDir, rawPath.substring(2))
            File(rawPath).isAbsolute -> File(rawPath)
            else -> File(baseDir, rawPath)
        }
        return Resolution.Complete(
            storeFile = storeFile,
            storePassword = values.getValue(Item.STORE_PASSWORD)!!,
            keyAlias = values.getValue(Item.KEY_ALIAS)!!,
            keyPassword = values.getValue(Item.KEY_PASSWORD)!!,
        )
    }

    fun missingMessage(app: String, missing: List<String>): String =
        "リリース署名の値が足りない（$app）: ${missing.joinToString()}。" +
            "~/.gradle/gradle.properties・-P・環境変数 ORG_GRADLE_PROJECT_<プロパティ名> のどれかで渡す。" +
            "未署名のままでよいなら androidKitSigning { requireOnRelease = false }。"

    /** 署名済みの成果物を作るタスク（APK の package、AAB の sign）。debug やコンパイルは止めない。 */
    private val releasePackagingTask = Regex("package\\w*Release|sign\\w*ReleaseBundle")

    fun isReleasePackagingTask(taskName: String): Boolean = releasePackagingTask.matches(taskName)
}
