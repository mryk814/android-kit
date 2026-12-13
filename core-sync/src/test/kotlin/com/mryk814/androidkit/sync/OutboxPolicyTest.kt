package com.mryk814.androidkit.sync

import org.junit.Assert.assertEquals
import org.junit.Test

class OutboxPolicyTest {

    @Test
    fun retriesOnNetworkFailureAndTransientStatuses() {
        assertEquals(OutboxPolicy.Outcome.Retry, OutboxPolicy.classify(null))
        assertEquals(OutboxPolicy.Outcome.Retry, OutboxPolicy.classify(408))
        assertEquals(OutboxPolicy.Outcome.Retry, OutboxPolicy.classify(429))
        assertEquals(OutboxPolicy.Outcome.Retry, OutboxPolicy.classify(500))
        assertEquals(OutboxPolicy.Outcome.Retry, OutboxPolicy.classify(502))
        assertEquals(OutboxPolicy.Outcome.Retry, OutboxPolicy.classify(503))
    }

    @Test
    fun deliversOn2xx() {
        assertEquals(OutboxPolicy.Outcome.Delivered, OutboxPolicy.classify(200))
        assertEquals(OutboxPolicy.Outcome.Delivered, OutboxPolicy.classify(201))
        assertEquals(OutboxPolicy.Outcome.Delivered, OutboxPolicy.classify(204))
    }

    @Test
    fun keepsForFixOnUnmarked401_403_404() {
        // 印の無い 404 は、DELETE でも「もう消えた」とはみなさない（ポート違いなら消したい物が残る）。
        assertEquals(OutboxPolicy.Outcome.NeedsFix(401), OutboxPolicy.classify(401))
        assertEquals(OutboxPolicy.Outcome.NeedsFix(403), OutboxPolicy.classify(403))
        assertEquals(OutboxPolicy.Outcome.NeedsFix(404), OutboxPolicy.classify(404))
    }

    @Test
    fun keepsForFixOnRedirects() {
        // リダイレクトを追わないクライアントで、URL の誤りか認証の門（Cloudflare Access）への転送。表に無い行。
        assertEquals(OutboxPolicy.Outcome.NeedsFix(301), OutboxPolicy.classify(301))
        assertEquals(OutboxPolicy.Outcome.NeedsFix(302), OutboxPolicy.classify(302))
        assertEquals(OutboxPolicy.Outcome.NeedsFix(308), OutboxPolicy.classify(308))
    }

    @Test
    fun failsNonBlockingOnRefused4xxAndMarks409Conflict() {
        assertEquals(OutboxPolicy.Outcome.Failed(409, conflict = true), OutboxPolicy.classify(409))
        assertEquals(OutboxPolicy.Outcome.Failed(400, conflict = false), OutboxPolicy.classify(400))
        assertEquals(OutboxPolicy.Outcome.Failed(413, conflict = false), OutboxPolicy.classify(413))
        assertEquals(OutboxPolicy.Outcome.Failed(422, conflict = false), OutboxPolicy.classify(422))
        // 表に無い 4xx は、400 と同じく中身を断られた側に寄せる。
        assertEquals(OutboxPolicy.Outcome.Failed(405, conflict = false), OutboxPolicy.classify(405))
        assertEquals(OutboxPolicy.Outcome.Failed(415, conflict = false), OutboxPolicy.classify(415))
    }

    @Test
    fun appVerdictWithOwnMarkWins() {
        // 自分の印つきの「もう無い」への DELETE は、アプリが届いたと答えてよい。
        assertEquals(
            OutboxPolicy.Outcome.Delivered,
            OutboxPolicy.classify(404, appVerdict = OutboxPolicy.Outcome.Delivered),
        )
        assertEquals(
            OutboxPolicy.Outcome.Failed(422, conflict = false),
            OutboxPolicy.classify(503, appVerdict = OutboxPolicy.Outcome.Failed(422, conflict = false)),
        )
        assertEquals(OutboxPolicy.Outcome.Retry, OutboxPolicy.classify(400, appVerdict = OutboxPolicy.Outcome.Retry))
    }

    @Test
    fun definesExpectedIdempotencyHeaderName() {
        assertEquals("X-Idempotency-Key", OutboxPolicy.HEADER_IDEMPOTENCY_KEY)
    }
}
