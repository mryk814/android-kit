package com.mryk814.androidkit.network

import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException

/**
 * 通信・HTTP 応答の失敗理由を統一的に扱うエラー型。
 */
sealed interface NetworkError {
    /** ネットワーク未接続・DNS 解決不能・接続拒否などのオフライン系失敗。 */
    data class Offline(val cause: Throwable? = null) : NetworkError

    /** 接続・読み取り・呼び出し全体のタイムアウト、または HTTP 408。 */
    data class Timeout(val cause: Throwable? = null) : NetworkError

    /** 認証・認可失敗（HTTP 401 / 403）。 */
    data class Unauthorized(val httpStatus: Int, val body: String? = null) : NetworkError

    /** 認証・408 以外の 4xx クライアントエラー。 */
    data class ClientError(val httpStatus: Int, val body: String? = null) : NetworkError

    /** 5xx サーバーエラー。 */
    data class ServerError(val httpStatus: Int, val body: String? = null) : NetworkError

    /** 分類外の例外や想定外の HTTP ステータス。 */
    data class Unknown(
        val cause: Throwable? = null,
        val httpStatus: Int? = null,
        val message: String? = null,
    ) : NetworkError

    companion object {
        /** 例外から [NetworkError] へ分類する。 */
        fun fromThrowable(throwable: Throwable): NetworkError = when (throwable) {
            is SocketTimeoutException -> Timeout(throwable)
            is InterruptedIOException -> {
                val msg = throwable.message.orEmpty()
                if (msg.contains("timeout", ignoreCase = true) || msg.contains("canceled", ignoreCase = true)) {
                    Timeout(throwable)
                } else {
                    Offline(throwable)
                }
            }
            is IOException -> Offline(throwable)
            else -> Unknown(cause = throwable, message = throwable.message)
        }

        /** HTTP ステータスコード（2xx 以外を想定）から [NetworkError] へ分類する。 */
        fun fromHttpStatus(httpStatus: Int, body: String? = null): NetworkError = when (httpStatus) {
            401, 403 -> Unauthorized(httpStatus, body)
            408 -> Timeout()
            in 400..499 -> ClientError(httpStatus, body)
            in 500..599 -> ServerError(httpStatus, body)
            else -> Unknown(httpStatus = httpStatus, message = body)
        }
    }
}
