package com.mryk814.androidkit.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

/**
 * `/healthz` → 認証確認エンドポイントの 2 段階でサーバー疎通を確認するチェッカー。
 * 1 段階目で到達性とサーバーの健全性を確かめ、2 段階目で Bearer トークンと追加ヘッダの有効性を確かめる。
 *
 * リダイレクトは追わない。Cloudflare Access はサービストークンが無い・違う時に既定でログイン画面
 *（別のホスト）へ 302 で送るので、追うとログイン画面の 200 を疎通と取り違え、
 * 追った先へ `extraHeaders`（Access の Secret）まで送ってしまう。別のホストへのリダイレクトは
 * 認証の門で止められたとして [NetworkError.Unauthorized]、同じホストへのものは [NetworkError.Unknown] にする。
 */
class ConnectionChecker(
    client: OkHttpClient,
    private val healthPath: String = DEFAULT_HEALTH_PATH,
    private val authPath: String = DEFAULT_AUTH_PATH,
) {
    private val client: OkHttpClient = client.newBuilder()
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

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
                    return@withContext CheckResult.HealthFailed(response.toError())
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
                if (!response.isSuccessful) {
                    return@withContext CheckResult.AuthFailed(response.toError())
                }
                CheckResult.Connected(
                    healthStatus = healthStatus,
                    authStatus = response.code,
                    authBody = response.body.string().takeIf { it.isNotBlank() },
                )
            }
        } catch (t: Throwable) {
            CheckResult.AuthFailed(NetworkError.fromThrowable(t))
        }
    }

    private fun Response.toError(): NetworkError {
        if (isRedirect) {
            val target = header("Location")?.let { request.url.resolve(it) }
            val detail = "redirect to ${target ?: "(no Location)"}"
            return if (target != null && !target.sameOrigin(request.url)) {
                NetworkError.Unauthorized(code, detail)
            } else {
                NetworkError.Unknown(httpStatus = code, message = detail)
            }
        }
        val body = body.string().takeIf { it.isNotBlank() }
        return NetworkError.fromHttpStatus(code, body)
    }

    private fun HttpUrl.sameOrigin(other: HttpUrl): Boolean =
        scheme == other.scheme && host == other.host && port == other.port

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
