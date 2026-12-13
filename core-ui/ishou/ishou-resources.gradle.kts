// kotoba の ishou/tokens.json（写しは core-ui/ishou/tokens.json）から、Android の色のリソースを作る。
//
//   ./gradlew :core-ui:generateIshouResources  # 写しから res/values*/ishou_colors.xml を作り直す
//   ./gradlew :core-ui:checkIshouResources     # 作った物が写しと合うか（preBuild の前に必ず走る）
//
// 作った XML は Git に入れる。アプリは手で色を写さず、:core-ui に頼って @color/ishou_* を引く。
// 写しが変わったのに作り直していないと、ビルド（CI・publish・アプリの複合ビルド）が落ちる。
// kotoba の tokens.css には寸法のトークンが無いので、作るのは色だけ（寸法が増えたらここに足す）。

import groovy.json.JsonSlurper

val ishouTokensFile = layout.projectDirectory.file("ishou/tokens.json")
val ishouResDir = layout.projectDirectory.dir("src/main/res")

/** CSS の #RGB・#RRGGBB・#RRGGBBAA を Android の #RRGGBB・#AARRGGBB にする。ほかの形は止める。 */
fun ishouAndroidHex(token: String, css: String): String {
    val v = css.trim().removePrefix("#").uppercase()
    require(css.trim().startsWith("#") && v.all { it in "0123456789ABCDEF" }) {
        "$token の値 $css は #RRGGBB の形ではない。kotoba の export-tokens.cjs で解決した値を写す"
    }
    return when (v.length) {
        3 -> "#" + v.map { "$it$it" }.joinToString("")
        6 -> "#$v"
        8 -> "#" + v.substring(6) + v.substring(0, 6)
        else -> throw IllegalArgumentException("$token の値 $css は #RGB・#RRGGBB・#RRGGBBAA のどれでもない")
    }
}

/** `--color-paper` → `ishou_paper`、`--iro-kaki` → `ishou_iro_kaki`。 */
fun ishouResName(token: String): String {
    val bare = token.removePrefix("--")
    val name = if (bare.startsWith("color-")) bare.removePrefix("color-") else bare
    return "ishou_" + name.replace('-', '_')
}

/** 写しの tokens.json から、res の相対パス → XML の中身を作る。夜だけの色は認めない（昼の既定が無いと落ちる）。 */
fun renderIshouResources(json: String): Map<String, String> {
    @Suppress("UNCHECKED_CAST")
    val root = JsonSlurper().parseText(json) as Map<String, Any?>

    @Suppress("UNCHECKED_CAST")
    fun colors(mode: String): Map<String, String> {
        val block = root[mode] as? Map<String, Any?> ?: throw IllegalArgumentException("tokens.json に $mode が無い")
        val out = LinkedHashMap<String, String>()
        for (kind in listOf("color", "iro")) {
            val group = block[kind] as? Map<String, Any?> ?: continue
            for ((token, value) in group) out[token] = ishouAndroidHex(token, value.toString())
        }
        return out
    }

    val light = colors("light")
    val dark = colors("dark")
    val nightOnly = dark.keys - light.keys
    require(nightOnly.isEmpty()) { "夜にだけある色 $nightOnly は昼の既定が無いので作れない" }

    fun xml(map: Map<String, String>, note: String): String = buildString {
        append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n")
        append("<!-- 作った物。手で直さない。kotoba の ishou/tokens.json（写しは core-ui/ishou/tokens.json）の").append(note)
        append("から ./gradlew :core-ui:generateIshouResources で作る。 -->\n")
        append("<resources>\n")
        for ((token, hex) in map) append("    <color name=\"").append(ishouResName(token)).append("\">").append(hex).append("</color>\n")
        append("</resources>\n")
    }
    return linkedMapOf(
        "values/ishou_colors.xml" to xml(light, "昼（light）"),
        "values-night/ishou_colors.xml" to xml(dark, "夜（dark）"),
    )
}

val generateIshouResources by tasks.registering {
    group = "ishou"
    description = "core-ui/ishou/tokens.json から res/values*/ishou_colors.xml を作り直す。"
    val tokens = ishouTokensFile
    val res = ishouResDir
    inputs.file(tokens)
    doLast {
        for ((path, text) in renderIshouResources(tokens.asFile.readText())) {
            val target = res.file(path).asFile
            target.parentFile.mkdirs()
            target.writeText(text)
        }
        logger.lifecycle("作り直した。`git diff core-ui/src/main/res` で差を見る。")
    }
}

val checkIshouResources by tasks.registering {
    group = "ishou"
    description = "res/values*/ishou_colors.xml が core-ui/ishou/tokens.json から作った物と同じかを確かめる。"
    val tokens = ishouTokensFile
    val res = ishouResDir
    inputs.file(tokens)
    inputs.files(res.file("values/ishou_colors.xml"), res.file("values-night/ishou_colors.xml")).optional()
    val stamp = layout.buildDirectory.file("ishou/check-resources.ok")
    outputs.file(stamp)
    doLast {
        val stale = renderIshouResources(tokens.asFile.readText()).filter { (path, text) ->
            val file = res.file(path).asFile
            !file.isFile || file.readText().replace("\r\n", "\n") != text
        }.keys
        if (stale.isNotEmpty()) {
            throw GradleException(
                "色のリソースが tokens.json の写しと合わない: $stale。" +
                    "`./gradlew :core-ui:generateIshouResources` で作り直してコミットする（手で直さない）。",
            )
        }
        stamp.get().asFile.apply { parentFile.mkdirs(); writeText("ok\n") }
    }
}

// CI・publish・アプリの複合ビルドのどれでも、古いリソースのまま組み上げない。
tasks.matching { it.name == "preBuild" }.configureEach { dependsOn(checkIshouResources) }
