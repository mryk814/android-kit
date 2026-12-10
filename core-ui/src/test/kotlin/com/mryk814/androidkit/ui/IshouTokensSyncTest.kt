package com.mryk814.androidkit.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.lang.reflect.Modifier

/**
 * core-ui/ishou/tokens.json（kotoba の正本の写し）と Kotlin 側の色・用語の食い違いを落とす。
 *
 * 正本に新しいトークンが増えた時も、対応先か「写さない理由」を書くまで落ちる。
 * 写しの更新は `./gradlew :core-ui:syncIshouTokens`、正本との差だけ見るなら `checkIshouTokensUpstream`。
 */
class IshouTokensSyncTest {

    private val tokens: JsonObject by lazy {
        val path = System.getProperty("ishou.tokens") ?: "ishou/tokens.json"
        Json.parseToJsonElement(File(path).readText()).jsonObject
    }

    private fun group(mode: String, kind: String): Map<String, String> =
        tokens.getValue(mode).jsonObject.getValue(kind).jsonObject
            .mapValues { it.value.jsonPrimitive.content }

    private fun hex(value: String): Color {
        require(Regex("#[0-9a-fA-F]{6}").matches(value)) { "6 桁の #RRGGBB だけ読める: $value" }
        return Color(0xFF000000 or value.substring(1).toLong(16))
    }

    private fun IshouColors.byToken(): Map<String, Color> = mapOf(
        "--color-paper" to paper,
        "--color-paper-raised" to paperRaised,
        "--color-paper-sunken" to paperSunken,
        "--color-ink" to ink,
        "--color-ink-secondary" to inkSecondary,
        "--color-ink-faint" to inkFaint,
        "--color-rule" to rule,
        "--color-ai" to ai,
        "--color-ai-strong" to aiStrong,
        "--color-ai-bg" to aiBg,
        "--color-ai-bd" to aiBd,
        "--color-seal" to seal,
        "--color-seal-strong" to sealStrong,
        "--color-seal-bg" to sealBg,
        "--color-seal-bd" to sealBd,
        "--color-wish" to wish,
        "--color-heard" to heard,
        "--color-like" to like,
    )

    private val toolColorsByToken = mapOf(
        "--iro-fukamidori" to IshouToolColors.Fukamidori,
        "--iro-kaki" to IshouToolColors.Kaki,
        "--iro-kaki-strong" to IshouToolColors.KakiStrong,
        "--iro-enji" to IshouToolColors.Enji,
        "--iro-yamabuki-cha" to IshouToolColors.YamabukiCha,
        "--iro-nando" to IshouToolColors.Nando,
    )

    /** 写さないトークンと理由。 */
    private val notMapped = mapOf(
        "--color-candidate" to "正本でも --color-ink-secondary の別名。inkSecondary を使う",
        "--color-candidate-bd" to "正本でも --color-ink-faint の別名。inkFaint を使う",
    )

    /**
     * 正本と分かっていて違えている値。正本が直って一致したら、ここから消すよう検査が知らせる。
     * 正本の夜が藍染紙へ移った時、この 8 つは写されず墨の頃の暖色のまま残った（kotoba#21）。
     */
    private val knownDarkDeviations = setOf(
        "--color-paper-sunken",
        "--color-rule",
        "--color-ai-strong",
        "--color-ai-bg",
        "--color-ai-bd",
        "--color-seal-strong",
        "--color-seal-bg",
        "--color-seal-bd",
    )

    private fun assertFollows(
        label: String,
        upstream: Map<String, String>,
        local: Map<String, Color>,
        deviations: Set<String> = emptySet(),
    ) {
        val problems = mutableListOf<String>()
        for ((token, value) in upstream) {
            if (token in notMapped) continue
            val mine = local[token]
            if (mine == null) {
                problems += "$token: Kotlin に対応先が無い（足すか notMapped に理由を書く）"
                continue
            }
            val same = mine == hex(value)
            when {
                token in deviations && same -> problems += "$token: 正本と一致した。knownDeviations から外す"
                token !in deviations && !same -> problems += "$token: 正本は $value、Kotlin は ${mine.hexString()}"
            }
        }
        for (token in local.keys - upstream.keys) {
            problems += "$token: 正本に無い（正本から消えたか、名前が変わった）"
        }
        assertTrue("$label が正本の写しと食い違う:\n" + problems.joinToString("\n"), problems.isEmpty())
    }

    private fun Color.hexString(): String = "#%06X".format(toArgb() and 0xFFFFFF)

    @Test
    fun washiFollowsLightTokens() {
        assertFollows("IshouPresets.Washi", group("light", "color"), IshouPresets.Washi.byToken())
    }

    @Test
    fun aizomeFollowsDarkTokens() {
        assertFollows(
            "IshouPresets.Aizome",
            group("dark", "color"),
            IshouPresets.Aizome.byToken(),
            deviations = knownDarkDeviations,
        )
    }

    @Test
    fun toolColorsFollowIroTokens() {
        assertFollows("IshouToolColors", group("light", "iro"), toolColorsByToken)
        assertEquals("夜の道具の一色は各アプリが持つ決まり", emptyMap<String, String>(), group("dark", "iro"))
    }

    @Test
    fun labelsMatchGlossaryTerms() {
        val terms = tokens.getValue("glossary").jsonArray
            .flatMap { it.jsonObject.getValue("term").jsonPrimitive.content.split("／") }
            .toSet()
        val labels = IshouLabels::class.java.declaredFields
            .filter { Modifier.isStatic(it.modifiers) && it.type == String::class.java }
            .associate { it.name to it.get(null) as String }
        // 用語ではなく、「消す」に添える決まり文句（用語表の meaning に書かれている）。
        val phrases = setOf("DELETE_WARNING")

        val unknown = labels.filterKeys { it !in phrases }.filterValues { it !in terms }
        val missing = terms - labels.values.toSet()
        assertTrue("用語表に無い IshouLabels: $unknown", unknown.isEmpty())
        assertTrue("IshouLabels に無い用語: $missing", missing.isEmpty())
    }
}
