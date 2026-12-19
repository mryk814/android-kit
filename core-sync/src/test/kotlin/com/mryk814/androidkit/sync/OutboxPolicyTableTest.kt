package com.mryk814.androidkit.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import java.security.MessageDigest

/**
 * kotoba の `okuri/status.tsv`（写しは `core-sync/okuri/`）の全行で [OutboxPolicy.classify] を照合する。
 * 表に行が増えて、ここが知らない返事や分け方が出たら落ちる（黙って通さない）。
 */
class OutboxPolicyTableTest {

    private val dir = File(System.getProperty("okuri.dir") ?: error("okuri.dir が無い（build.gradle.kts の testOptions）"))

    private data class Row(val reply: String, val mark: String, val name: String, val verdict: String)

    private fun rows(): List<Row> = File(dir, "status.tsv").readLines()
        .filter { it.isNotBlank() && !it.startsWith("#") }
        .drop(1) // 見出し（返事・印・名前・分け方）
        .map { line ->
            val cols = line.split("\t")
            assertEquals("4 列ではない行: $line", 4, cols.size)
            Row(cols[0], cols[1], cols[2], cols[3])
        }

    /** 表の「返事」を、classify に渡す応答に開く。null は応答が無かった（届かない・時間切れ）。 */
    private fun statusesFor(reply: String): List<Int?> = when (reply) {
        "届かない" -> listOf(null)
        "時間切れ" -> listOf(null, 408)
        "5xx" -> listOf(500, 502, 503, 504, 599)
        else -> listOf(reply.toIntOrNull() ?: fail("表の返事 $reply を知らない。statusesFor に足す") as Nothing)
    }

    private fun matches(verdict: String, outcome: OutboxPolicy.Outcome): Boolean = when (verdict) {
        "つながったら送る" -> outcome == OutboxPolicy.Outcome.Retry
        "直すと送れる" -> outcome is OutboxPolicy.Outcome.NeedsFix
        "受け取られなかった" -> outcome is OutboxPolicy.Outcome.Failed
        else -> fail("表の分け方 $verdict を知らない。OutboxPolicy と matches に足す") as Nothing
    }

    @Test
    fun everyDefaultRowMatchesTheTable() {
        val defaults = rows().filter { it.mark == "なし" || (it.mark == "あり" && it.name == "合わない") }
        assertTrue("表の既定の行が少なすぎる: ${defaults.size}", defaults.size >= 20)
        for (row in defaults) {
            for (status in statusesFor(row.reply)) {
                // 印が無い時も、名前が合わない時も、アプリの答えは渡さない（同じ既定を使う）。
                val outcome = OutboxPolicy.classify(status)
                assertTrue("$row: $status は ${row.verdict} のはずが $outcome", matches(row.verdict, outcome))
            }
        }
    }

    @Test
    fun ownMarkRowLetsTheAppAnswerWin() {
        val own = rows().filter { it.mark == "あり" && it.name == "合う" }
        assertEquals(listOf(Row("*", "あり", "合う", "アプリの印に従う")), own)
        val verdicts = listOf(
            OutboxPolicy.Outcome.Delivered,
            OutboxPolicy.Outcome.Retry,
            OutboxPolicy.Outcome.NeedsFix(404),
            OutboxPolicy.Outcome.Failed(422, conflict = false),
        )
        val every = rows().filter { it.reply != "*" }.flatMap { statusesFor(it.reply) }.distinct()
        for (status in every) {
            for (verdict in verdicts) {
                assertEquals("$status に印つきの $verdict", verdict, OutboxPolicy.classify(status, appVerdict = verdict))
            }
        }
    }

    @Test
    fun everyRowIsKnown() {
        for (row in rows()) {
            assertTrue("印の列: $row", row.mark in setOf("なし", "あり"))
            assertTrue("名前の列: $row", row.name in setOf("-", "合う", "合わない"))
            assertTrue("印なしなら名前は -: $row", row.mark != "なし" || row.name == "-")
        }
    }

    @Test
    fun copyIsNotHandEdited() {
        // syncKotoba（syncOkuri）が書いた MANIFEST の sha256 と写しが合うか。写しは手で直さず、kotoba で直して写し直す。
        val manifest = File(dir, "MANIFEST").readLines()
        val recorded = manifest.map { it.split("\t") }.single { it[0] == "file" && it[1] == "status.tsv" }[2]
        val actual = MessageDigest.getInstance("SHA-256").digest(File(dir, "status.tsv").readBytes())
            .joinToString("") { "%02x".format(it) }
        assertEquals("status.tsv が MANIFEST と合わない（手で直した？ 改行が CRLF になった？）", recorded, actual)
    }
}
