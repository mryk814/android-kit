package com.mryk814.androidkit.sync

/**
 * 端末 Outbox からサーバーへの書き込み送出ポリシー。
 *
 * - 書き込みはまず端末に保存し、届いたと確かめてから消す。送れなかった物は、どの分け方でも行を残す。
 * - 1 件ごとに UUIDv7 の [HEADER_IDEMPOTENCY_KEY] を付けて再送時の二重適用を防ぐ。
 * - 送れなかった理由の分け方は kotoba の `okuri/status.tsv`（写しは `core-sync/okuri/`）に従う。
 *   つながったら送る（[Outcome.Retry]）／直すと送れる（[Outcome.NeedsFix]）／受け取られなかった（[Outcome.Failed]）。
 *   表と食い違わないことは `OutboxPolicyTableTest` が表の全行で確かめる。
 */
object OutboxPolicy {
    const val HEADER_IDEMPOTENCY_KEY = "X-Idempotency-Key"

    /** 1 回の送信タイムアウト目安（ミリ秒）。 */
    const val REQUEST_TIMEOUT_MILLIS = 15_000L

    /** 指数バックオフの初回待ち時間（ミリ秒）。WorkManager の BackoffPolicy.EXPONENTIAL に渡す。 */
    const val BACKOFF_INITIAL_MILLIS = 30_000L

    /** Outbox の行の状態。[Outcome] の分け方に対応する。どの状態の行も、本人が決めるまで消さない。 */
    enum class State { PENDING, SENT, NEEDS_FIX, FAILED }

    sealed interface Outcome {
        /** 届いた。Outbox 行を完了・削除してよい。 */
        data object Delivered : Outcome

        /** つながったら送る。時間をおいて同じ冪等キーで送り直す。 */
        data object Retry : Outcome

        /**
         * 直すと送れる。宛先か認証の設定が違うので、送り直しても今は通らない。
         * 行は残し（[State.NEEDS_FIX]）、時間で送り直さず、本人に設定を直してもらう。
         * 設定が直ったら、同じ冪等キーで送り直す（後ろの行も同じ答えになりやすい）。
         */
        data class NeedsFix(val httpStatus: Int) : Outcome

        /**
         * 受け取られなかった。相手が中身を断ったので、送り直しても同じ答えになる。
         * 後続行を止めず、行を残して（[State.FAILED]）本人に見せる。
         * [conflict] が `true` の場合は 409（サーバー側で既に確定済み等）を示す。
         */
        data class Failed(val httpStatus: Int, val conflict: Boolean) : Outcome
    }

    /**
     * 応答から次の扱いを分類する。
     *
     * @param httpStatus HTTP ステータスコード。応答が無かった（届かない・時間切れ）時は `null`。
     * @param appVerdict 応答の本文にアプリ自身の印（エラーの印の名前が自分と合うもの）があった時の、アプリの答え。
     *   表の「印あり・名前が合う」行のとおり、これがあれば既定より優先する。例えば `DELETE` への 404 を、
     *   自分の印つきの「もう無い」の時だけ [Outcome.Delivered] にする。印が無い時・名前が合わない時は `null` を渡す
     *   （ポート違いで別のアプリや中継の機器が返した答えかもしれないので、既定で分ける）。
     */
    fun classify(httpStatus: Int?, appVerdict: Outcome? = null): Outcome {
        if (appVerdict != null) return appVerdict
        return when {
            httpStatus == null -> Outcome.Retry
            httpStatus in 200..299 -> Outcome.Delivered
            // 表の「時間切れ」。サーバーが待ちきれなかったと言っている。
            httpStatus == 408 || httpStatus == 429 -> Outcome.Retry
            httpStatus >= 500 -> Outcome.Retry
            // 表の 401・403・404：宛先か認証が違う。入れた物は手放さない。
            httpStatus == 401 || httpStatus == 403 || httpStatus == 404 -> Outcome.NeedsFix(httpStatus)
            // 表に無い行。KitHttpClient はリダイレクトを追わないので、3xx は URL の誤り（http と https、
            // パス）か、前に立つ認証の門（Cloudflare Access のログイン画面）への転送で、どちらも設定で直す。
            httpStatus in 300..399 -> Outcome.NeedsFix(httpStatus)
            // 400・409・413・422 と、表に無いほかの 4xx：中身を断られた。
            else -> Outcome.Failed(httpStatus, conflict = httpStatus == 409)
        }
    }
}
