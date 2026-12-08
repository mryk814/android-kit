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
    fun deliversOn2xxAndIdempotentDelete404() {
        assertEquals(OutboxPolicy.Outcome.Delivered, OutboxPolicy.classify(200))
        assertEquals(OutboxPolicy.Outcome.Delivered, OutboxPolicy.classify(201))
        assertEquals(OutboxPolicy.Outcome.Delivered, OutboxPolicy.classify(204))
        assertEquals(OutboxPolicy.Outcome.Delivered, OutboxPolicy.classify(404, method = "DELETE"))
        assertEquals(OutboxPolicy.Outcome.Delivered, OutboxPolicy.classify(404, method = "delete"))
    }

    @Test
    fun failsNonBlockingOn4xxAndMarks409Conflict() {
        assertEquals(OutboxPolicy.Outcome.Failed(409, conflict = true), OutboxPolicy.classify(409))
        assertEquals(OutboxPolicy.Outcome.Failed(404, conflict = false), OutboxPolicy.classify(404, method = "POST"))
        assertEquals(OutboxPolicy.Outcome.Failed(404, conflict = false), OutboxPolicy.classify(404))
        assertEquals(OutboxPolicy.Outcome.Failed(400, conflict = false), OutboxPolicy.classify(400))
        assertEquals(OutboxPolicy.Outcome.Failed(401, conflict = false), OutboxPolicy.classify(401))
        assertEquals(OutboxPolicy.Outcome.Failed(422, conflict = false), OutboxPolicy.classify(422))
        assertEquals(OutboxPolicy.Outcome.Failed(302, conflict = false), OutboxPolicy.classify(302))
    }

    @Test
    fun definesExpectedIdempotencyHeaderName() {
        assertEquals("X-Idempotency-Key", OutboxPolicy.HEADER_IDEMPOTENCY_KEY)
    }
}
