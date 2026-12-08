package com.mryk814.androidkit.sync

import java.security.SecureRandom

/**
 * RFC 9562 の UUIDv7（先頭 48bit がミリ秒エポック時刻）。
 * Outbox の `X-Idempotency-Key` やクライアント生成 ID に利用する。
 * 時刻順に並ぶため、サーバー側の適用履歴やログを送信順に辿れる。
 */
object UuidV7 {
    private val random = SecureRandom()

    fun generate(nowMillis: Long = System.currentTimeMillis()): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        for (i in 0 until 6) {
            bytes[i] = (nowMillis ushr (8 * (5 - i))).toByte()
        }
        bytes[6] = ((bytes[6].toInt() and 0x0F) or 0x70).toByte() // version 7
        bytes[8] = ((bytes[8].toInt() and 0x3F) or 0x80).toByte() // variant 10
        val hex = bytes.joinToString("") { "%02x".format(it) }
        return "${hex.substring(0, 8)}-${hex.substring(8, 12)}-${hex.substring(12, 16)}-" +
            "${hex.substring(16, 20)}-${hex.substring(20)}"
    }

    /** 先頭 48bit の時刻（ミリ秒）を取り出す。UUIDv7 形式でなければ `null`。 */
    fun timestampMillis(uuid: String): Long? {
        val hex = uuid.replace("-", "").lowercase()
        if (hex.length != 32 || hex[12] != '7') return null
        return hex.substring(0, 12).toLongOrNull(16)
    }
}
