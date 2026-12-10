package com.mryk814.androidkit.network

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * 共通のタイムアウト・User-Agent・追加ヘッダを備えた OkHttpClient ビルダー。
 *
 * 既定ではリダイレクトを追わない。OkHttp は別のホストへ追う時に Authorization だけを外し、
 * `extraHeaders`（Cloudflare Access の Secret など）はそのまま送る。また Access はトークンが切れると
 * ログイン画面へ 302 で送るので、追うと HTML の 200 を API の応答として受け取ってしまう。
 * 追わなければ 3xx がそのまま返り、呼び出し側は失敗として扱える。
 */
object KitHttpClient {
    const val DEFAULT_CONNECT_TIMEOUT_MILLIS = 10_000L
    const val DEFAULT_CALL_TIMEOUT_MILLIS = 15_000L

    fun baseHttpClient(
        userAgent: String,
        connectTimeoutMillis: Long = DEFAULT_CONNECT_TIMEOUT_MILLIS,
        callTimeoutMillis: Long = DEFAULT_CALL_TIMEOUT_MILLIS,
        extraHeaders: Map<String, String> = emptyMap(),
        followRedirects: Boolean = false,
    ): OkHttpClient {
        val headerSnapshot = extraHeaders.toMap()
        val headerInterceptor = Interceptor { chain ->
            val original = chain.request()
            val builder = original.newBuilder()
            if (userAgent.isNotBlank() && original.header("User-Agent") == null) {
                builder.header("User-Agent", userAgent)
            }
            for ((name, value) in headerSnapshot) {
                if (original.header(name) == null) {
                    builder.header(name, value)
                }
            }
            chain.proceed(builder.build())
        }

        return OkHttpClient.Builder()
            .connectTimeout(connectTimeoutMillis, TimeUnit.MILLISECONDS)
            .callTimeout(callTimeoutMillis, TimeUnit.MILLISECONDS)
            .followRedirects(followRedirects)
            .followSslRedirects(followRedirects)
            .addInterceptor(headerInterceptor)
            .build()
    }
}
