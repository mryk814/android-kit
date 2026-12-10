package com.mryk814.androidkit.network

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

/**
 * CF Tunnel + Access の前に置いた時の動き（サービストークンのヘッダ、Access の止め方）を
 * 手元の MockWebServer で再現する。実際の Access 相手の確認は awai#231 の後。
 */
class ConnectionCheckerTest {
    private val server = MockWebServer()
    private val accessHeaders = mapOf(
        "CF-Access-Client-Id" to "client-id.access",
        "CF-Access-Client-Secret" to "client-secret",
    )

    @Before
    fun start() = server.start()

    @After
    fun stop() = server.close()

    private fun config(headers: Map<String, String> = accessHeaders) = ServerConfig(
        baseUrl = server.url("/").toString().trimEnd('/'),
        token = "api-token",
        extraHeaders = headers,
    )

    // リダイレクトを追うクライアントを渡しても、ConnectionChecker 自身が追わないことを確かめる。
    private fun checker() =
        ConnectionChecker(KitHttpClient.baseHttpClient(userAgent = "kit-test/1", followRedirects = true))

    private fun ok(body: String = "") = MockResponse.Builder().code(200).body(body).build()

    @Test
    fun sendsAccessHeadersOnBothStepsAndTokenOnlyOnAuth() = runBlocking {
        server.enqueue(ok("ok"))
        server.enqueue(ok("""{"user":"me"}"""))

        val result = checker().check(config())

        assertEquals(ConnectionChecker.CheckResult.Connected(200, 200, """{"user":"me"}"""), result)
        val health = server.takeRequest()
        assertEquals("/healthz", health.url.encodedPath)
        assertEquals("client-id.access", health.headers["CF-Access-Client-Id"])
        assertEquals("client-secret", health.headers["CF-Access-Client-Secret"])
        assertNull("healthz にトークンを送らない", health.headers["Authorization"])
        assertEquals("kit-test/1", health.headers["User-Agent"])

        val auth = server.takeRequest()
        assertEquals("/api/v1/session", auth.url.encodedPath)
        assertEquals("Bearer api-token", auth.headers["Authorization"])
        assertEquals("client-secret", auth.headers["CF-Access-Client-Secret"])
    }

    @Test
    fun accessDenialAtHealthIsUnauthorized() = runBlocking {
        // Access の「Service Auth で 401 を返す」設定、またはポリシーで弾かれた時。
        server.enqueue(MockResponse.Builder().code(403).body("Forbidden").build())

        val result = checker().check(config())

        assertEquals(
            ConnectionChecker.CheckResult.HealthFailed(NetworkError.Unauthorized(403, "Forbidden")),
            result,
        )
        assertEquals(1, server.requestCount)
    }

    @Test
    fun accessLoginRedirectIsUnauthorizedAndNotFollowed() = runBlocking {
        // Access の既定：サービストークンが無い・違う時、ログイン画面（別のホスト）へ 302 で送る。
        // 追うとログイン画面の 200 を「つながる」と取り違え、しかも追った先へ Secret を送ってしまう。
        val loginHost = MockWebServer().apply { start() }
        try {
            loginHost.enqueue(ok("<html>Sign in</html>"))
            loginHost.enqueue(ok("<html>Sign in</html>"))
            val location = loginHost.url("/cdn-cgi/access/login").toString()
            server.enqueue(MockResponse.Builder().code(302).addHeader("Location", location).build())

            val result = checker().check(config())

            assertTrue("$result", result is ConnectionChecker.CheckResult.HealthFailed)
            val error = (result as ConnectionChecker.CheckResult.HealthFailed).error
            assertTrue("$error", error is NetworkError.Unauthorized)
            assertEquals(302, (error as NetworkError.Unauthorized).httpStatus)
            assertEquals("ログイン画面へは行かない（Secret を渡さない）", 0, loginHost.requestCount)
        } finally {
            loginHost.close()
        }
    }

    @Test
    fun sameOriginRedirectIsNotMistakenForAccess() = runBlocking {
        server.enqueue(MockResponse.Builder().code(301).addHeader("Location", "/healthz/").build())

        val result = checker().check(config())

        val error = (result as ConnectionChecker.CheckResult.HealthFailed).error
        assertTrue("$error", error is NetworkError.Unknown)
        assertEquals(301, (error as NetworkError.Unknown).httpStatus)
    }

    @Test
    fun badTokenIsAuthFailedUnauthorized() = runBlocking {
        server.enqueue(ok("ok"))
        server.enqueue(MockResponse.Builder().code(401).build())

        val result = checker().check(config())

        assertEquals(ConnectionChecker.CheckResult.AuthFailed(NetworkError.Unauthorized(401, null)), result)
    }

    @Test
    fun serverErrorAtHealthIsServerError() = runBlocking {
        server.enqueue(MockResponse.Builder().code(502).body("Bad gateway").build())

        val result = checker().check(config())

        assertEquals(
            ConnectionChecker.CheckResult.HealthFailed(NetworkError.ServerError(502, "Bad gateway")),
            result,
        )
    }

    @Test
    fun unreachableServerIsOffline() = runBlocking {
        val base = config()
        server.close()

        val result = checker().check(base)

        val error = (result as ConnectionChecker.CheckResult.HealthFailed).error
        assertTrue("$error", error is NetworkError.Offline)
    }

    @Test
    fun clientWideHeadersReachEveryRequestWithoutOverridingExplicitOnes() {
        val client = KitHttpClient.baseHttpClient(userAgent = "kit-test/1", extraHeaders = accessHeaders)
        server.enqueue(ok())
        server.enqueue(ok())

        client.newCall(okhttp3.Request.Builder().url(server.url("/api/v1/items")).build()).execute().close()
        client.newCall(
            okhttp3.Request.Builder().url(server.url("/api/v1/items"))
                .header("CF-Access-Client-Id", "per-request")
                .header("User-Agent", "explicit/2")
                .build(),
        ).execute().close()

        val first = server.takeRequest(1, TimeUnit.SECONDS)!!
        assertEquals("client-secret", first.headers["CF-Access-Client-Secret"])
        assertEquals("kit-test/1", first.headers["User-Agent"])
        val second = server.takeRequest(1, TimeUnit.SECONDS)!!
        assertEquals("per-request", second.headers["CF-Access-Client-Id"])
        assertEquals("explicit/2", second.headers["User-Agent"])
    }

    @Test
    fun clientDoesNotCarryAccessSecretAcrossRedirects() {
        val loginHost = MockWebServer().apply { start() }
        try {
            loginHost.enqueue(ok("<html>Sign in</html>"))
            val location = loginHost.url("/cdn-cgi/access/login").toString()
            server.enqueue(MockResponse.Builder().code(302).addHeader("Location", location).build())
            val client = KitHttpClient.baseHttpClient(userAgent = "kit-test/1", extraHeaders = accessHeaders)

            val code = client.newCall(okhttp3.Request.Builder().url(server.url("/api/v1/items")).build())
                .execute().use { it.code }

            assertEquals(302, code)
            assertEquals(0, loginHost.requestCount)
        } finally {
            loginHost.close()
        }
    }
}
