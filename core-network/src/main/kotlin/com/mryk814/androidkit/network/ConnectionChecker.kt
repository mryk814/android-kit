package com.mryk814.androidkit.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * `/healthz` → 認証確認エンドポイントの 2 段階でサーバー疎通を確認するチェッカー。
 * 1 段階目で到達性とサーバーの健全性を確かめ、2 段階目で Bearer トークンと追加ヘッダの有効性を確かめる。
 */
class ConnectionChecker(
    private val client: OkHttpClient,
    private val healthPath: String = DEFAULT_HEALTH_PATH,
    private val authPath: String = DEFAULT_AUTH_PATH,
) {
    sealed interface CheckResult {
        data class Connected(
            val healthStatus: Int,
            val authStatus: Int,
            val authBody: String? = null,
        ) : CheckResult

        data class HealthFailed(val error: NetworkError) : CheckResult

        data class AuthFailed(val error: NetworkError) : CheckResult
    }

    suspend fun check(config: ServerConfig): CheckResult = withContext(Dispatchers.IO) {
        val healthReq = Request.Builder()
            .url(config.resolveUrl(healthPath))
            .applyExtraHeaders(config.extraHeaders)
            .get()
            .build()

        val healthStatus = try {
            client.newCall(healthReq).execute().use { response ->
                if (!response.isSuccessful) {
                    val body = response.body.string().takeIf { it.isNotBlank() }
                    return@withContext CheckResult.HealthFailed(
                        NetworkError.fromHttpStatus(response.code, body),
                    )
                }
                response.code
            }
        } catch (t: Throwable) {
            return@withContext CheckResult.HealthFailed(NetworkError.fromThrowable(t))
        }

        val authReq = Request.Builder()
            .url(config.resolveUrl(authPath))
            .header("Authorization", "Bearer ${config.token}")
            .applyExtraHeaders(config.extraHeaders)
            .get()
            .build()

        try {
            client.newCall(authReq).execute().use { response ->
                val body = response.body.string().takeIf { it.isNotBlank() }
                if (!response.isSuccessful) {
                    return@withContext CheckResult.AuthFailed(
                        NetworkError.fromHttpStatus(response.code, body),
                    )
                }
                CheckResult.Connected(
                    healthStatus = healthStatus,
                    authStatus = response.code,
                    authBody = body,
                )
            }
        } catch (t: Throwable) {
            CheckResult.AuthFailed(NetworkError.fromThrowable(t))
        }
    }

    private fun Request.Builder.applyExtraHeaders(headers: Map<String, String>): Request.Builder {
        for ((name, value) in headers) {
            header(name, value)
        }
        return this
    }

    companion object {
        const val DEFAULT_HEALTH_PATH = "/healthz"
        const val DEFAULT_AUTH_PATH = "/api/v1/session"
    }
}
