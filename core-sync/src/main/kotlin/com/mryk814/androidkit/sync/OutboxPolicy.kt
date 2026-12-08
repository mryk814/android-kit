package com.mryk814.androidkit.sync

/**
 * 端末 Outbox からサーバーへの書き込み送出ポリシー。
 *
 * - 書き込みはまず端末に保存し、届いたと確かめてから消す。
 * - 1 件ごとに UUIDv7 の [HEADER_IDEMPOTENCY_KEY] を付けて再送時の二重適用を防ぐ。
 * - リトライ対象はネットワーク失敗（`null`）・5xx・408・429 のみ。
 * - `DELETE` に対する 404 は既に消えているため冪等に [Outcome.Delivered] とみなす。
 * - その他の 4xx（409 は `conflict = true`）は後続行を止めず [Outcome.Failed] として退避する。
 */
object OutboxPolicy {
    const val HEADER_IDEMPOTENCY_KEY = "X-Idempotency-Key"

    /** 1 回の送信タイムアウト目安（ミリ秒）。 */
    const val REQUEST_TIMEOUT_MILLIS = 15_000L

    /** 指数バックオフの初回待ち時間（ミリ秒）。WorkManager の BackoffPolicy.EXPONENTIAL に渡す。 */
    const val BACKOFF_INITIAL_MILLIS = 30_000L

    enum class State { PENDING, SENT, FAILED }

    sealed interface Outcome {
        /** 届いた。Outbox 行を完了・削除してよい。 */
        data object Delivered : Outcome

        /** 時間をおいて同じ冪等キーで送り直す。 */
        data object Retry : Outcome

        /**
         * 送り直しても通らないため非ブロッキングで退避する。
         * [conflict] が `true` の場合は 409（サーバー側で既に確定済み等）を示す。
         */
        data class Failed(val httpStatus: Int, val conflict: Boolean) : Outcome
    }

    /** HTTP ステータスコード（ネットワーク失敗・タイムアウトは `null`）から次の扱いを分類する。 */
    fun classify(httpStatus: Int?, method: String? = null): Outcome = when {
        httpStatus == null -> Outcome.Retry
        httpStatus in 200..299 -> Outcome.Delivered
        httpStatus == 404 && method.equals("DELETE", ignoreCase = true) -> Outcome.Delivered
        httpStatus == 408 || httpStatus == 429 -> Outcome.Retry
        httpStatus in 400..499 -> Outcome.Failed(httpStatus, conflict = httpStatus == 409)
        httpStatus >= 500 -> Outcome.Retry
        else -> Outcome.Failed(httpStatus, conflict = false)
    }
}
