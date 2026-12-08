package com.mryk814.androidkit.network

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * 繋ぎ先の URL を読める形に揃える。
 * 本番では tailscale serve 等の HTTPS だけを許可し、平文 HTTP は debug 限定のローカル接続先
 *（`localhost` / `127.0.0.1` / エミュレータ用 `10.0.2.2`）だけを通す。
 */
object BaseUrlRule {
    sealed interface Result {
        data class Ok(val baseUrl: String) : Result
        data class Rejected(val reason: String) : Result
    }

    private val debugCleartextHosts = setOf("localhost", "127.0.0.1", "10.0.2.2")

    fun normalize(input: String, allowDebugCleartext: Boolean = false): Result {
        val trimmed = input.trim().trimEnd('/')
        if (trimmed.isEmpty()) return Result.Rejected("URL が空です")
        val withScheme = if ("://" in trimmed) trimmed else "https://$trimmed"
        val url = withScheme.toHttpUrlOrNull() ?: return Result.Rejected("URL として読めません")
        if (url.query != null || url.fragment != null) {
            return Result.Rejected("? や # の付かない URL にしてください")
        }
        if (!url.isHttps) {
            val localOk = allowDebugCleartext && url.host in debugCleartextHosts
            if (!localOk) {
                return Result.Rejected("https の URL にしてください（tailscale serve）")
            }
        }
        return Result.Ok(url.toString().trimEnd('/'))
    }
}
