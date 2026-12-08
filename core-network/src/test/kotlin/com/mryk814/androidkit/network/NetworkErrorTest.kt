package com.mryk814.androidkit.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class NetworkErrorTest {

    @Test
    fun classifiesThrowables() {
        assertTrue(NetworkError.fromThrowable(SocketTimeoutException("read timed out")) is NetworkError.Timeout)
        assertTrue(NetworkError.fromThrowable(InterruptedIOException("timeout")) is NetworkError.Timeout)
        assertTrue(NetworkError.fromThrowable(UnknownHostException("nas.ts.net")) is NetworkError.Offline)
        assertTrue(NetworkError.fromThrowable(ConnectException("refused")) is NetworkError.Offline)
        assertTrue(NetworkError.fromThrowable(IOException("broken pipe")) is NetworkError.Offline)
        assertTrue(NetworkError.fromThrowable(IllegalStateException("unexpected")) is NetworkError.Unknown)
    }

    @Test
    fun classifiesHttpStatuses() {
        assertEquals(NetworkError.Unauthorized(401, "invalid"), NetworkError.fromHttpStatus(401, "invalid"))
        assertEquals(NetworkError.Unauthorized(403, null), NetworkError.fromHttpStatus(403))
        assertEquals(NetworkError.Timeout(), NetworkError.fromHttpStatus(408))
        assertEquals(NetworkError.ClientError(404, "not found"), NetworkError.fromHttpStatus(404, "not found"))
        assertEquals(NetworkError.ClientError(422, null), NetworkError.fromHttpStatus(422))
        assertEquals(NetworkError.ServerError(500, "err"), NetworkError.fromHttpStatus(500, "err"))
        assertEquals(NetworkError.ServerError(503, null), NetworkError.fromHttpStatus(503))
        assertEquals(NetworkError.Unknown(httpStatus = 302, message = "moved"), NetworkError.fromHttpStatus(302, "moved"))
    }
}
