// kotoba の ishou/tokens.json（写しは core-ui/ishou/tokens.json）から、Android の色のリソースを作る。
//
//   ./gradlew :core-ui:generateIshouResources  # 写しから res/values*/ishou_colors.xml を作り直す
//   ./gradlew :core-ui:checkIshouResources     # 作った物が写しと合うか（preBuild の前に必ず走る）
//
// 作った XML は Git に入れる。アプリは手で色を写さず、:core-ui に頼って @color/ishou_* を引く。
// 写しが変わったのに作り直していないと、ビルド（CI・publish・アプリの複合ビルド）が落ちる。
// kotoba の tokens.css には寸法のトークンが無いので、作るのは色だけ（寸法が増えたらここに足す）。
//
// タスクは実行時に Project に触れず、入出力をプロパティで受ける。アプリの複合ビルドは configuration cache
// を使うので、台本の関数や Project を doLast から引くと、試験が通っても BUILD FAILED になる。
package ishou

import groovy.json.JsonSlurper
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask

object IshouResources {
    /** res からの相対パス。昼と夜。 */
    val paths = listOf("values/ishou_colors.xml", "values-night/ishou_colors.xml")

    /** CSS の #RGB・#RRGGBB・#RRGGBBAA を Android の #RRGGBB・#AARRGGBB にする。ほかの形は止める。 */
    fun androidHex(token: String, css: String): String {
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
    fun resName(token: String): String {
        val bare = token.removePrefix("--")
        val name = if (bare.startsWith("color-")) bare.removePrefix("color-") else bare
        return "ishou_" + name.replace('-', '_')
    }

    /** 写しの tokens.json から、res の相対パス → XML の中身を作る。夜だけの色は認めない（昼の既定が無いと落ちる）。 */
    fun render(json: String): Map<String, String> {
        @Suppress("UNCHECKED_CAST")
        val root = JsonSlurper().parseText(json) as Map<String, Any?>

        @Suppress("UNCHECKED_CAST")
        fun colors(mode: String): Map<String, String> {
            val block = root[mode] as? Map<String, Any?> ?: throw IllegalArgumentException("tokens.json に $mode が無い")
            val out = LinkedHashMap<String, String>()
            for (kind in listOf("color", "iro")) {
                val group = block[kind] as? Map<String, Any?> ?: continue
                for ((token, value) in group) out[token] = androidHex(token, value.toString())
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
            for ((token, hex) in map) {
                append("    <color name=\"").append(resName(token)).append("\">").append(hex).append("</color>\n")
            }
            append("</resources>\n")
        }
        return linkedMapOf(
            paths[0] to xml(light, "昼（light）"),
            paths[1] to xml(dark, "夜（dark）"),
        )
    }
}

/** 写しから res の values と values-night の ishou_colors.xml を作り直す。src に直に書くので、手で呼ぶ時だけ動けばよい。 */
@UntrackedTask(because = "src/main/res に直に書く作り直しで、手で呼ぶ時だけ動く")
abstract class GenerateIshouResources : DefaultTask() {
    @get:InputFile
    abstract val tokens: RegularFileProperty

    @get:Internal
    abstract val resDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val res = resDir.get().asFile
        for ((path, text) in IshouResources.render(tokens.get().asFile.readText())) {
            val target = res.resolve(path)
            target.parentFile.mkdirs()
            target.writeText(text)
        }
        logger.lifecycle("作り直した。`git diff core-ui/src/main/res` で差を見る。")
    }
}

/** res の values と values-night の ishou_colors.xml が写しから作った物と同じかを確かめる。古ければ落とす。 */
abstract class CheckIshouResources : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val tokens: RegularFileProperty

    @get:Internal
    abstract val resDir: DirectoryProperty

    /** 比べる相手。無い時も入力の変化として拾い、作業の中で「無い」として落とす。 */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    val current: FileCollection
        get() = resDir.asFileTree.matching { include(IshouResources.paths) }

    /** 合っていた印。これがあるので、写しも XML も変わらなければ UP-TO-DATE で飛ばせる。 */
    @get:OutputFile
    abstract val stamp: RegularFileProperty

    @TaskAction
    fun check() {
        val res = resDir.get().asFile
        val stale = IshouResources.render(tokens.get().asFile.readText()).filter { (path, text) ->
            val file = res.resolve(path)
            !file.isFile || file.readText().replace("\r\n", "\n") != text
        }.keys
        if (stale.isNotEmpty()) {
            throw GradleException(
                "色のリソースが tokens.json の写しと合わない: $stale。" +
                    "`./gradlew :core-ui:generateIshouResources` で作り直してコミットする（手で直さない）。",
            )
        }
        stamp.get().asFile.writeText("ok\n")
    }
}
