package com.mryk814.androidkit.network

/**
 * サーバー接続先の構成。
 *
 * @property baseUrl 末尾 `/` なしのベース URL（例: `https://nas.example.ts.net`）
 * @property token Bearer 認証トークン
 * @property extraHeaders Cloudflare Access ヘッダ等の追加 HTTP ヘッダ
 */
data class ServerConfig(
    val baseUrl: String,
    val token: String,
    val extraHeaders: Map<String, String> = emptyMap(),
) {
    /** 相対パスを [baseUrl] に結合した完全な URL を返す。 */
    fun resolveUrl(path: String): String {
        val normalizedBase = baseUrl.trimEnd('/')
        val normalizedPath = path.trimStart('/')
        return if (normalizedPath.isEmpty()) normalizedBase else "$normalizedBase/$normalizedPath"
    }
}
