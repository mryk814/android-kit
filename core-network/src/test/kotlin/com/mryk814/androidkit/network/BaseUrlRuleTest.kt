package com.mryk814.androidkit.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BaseUrlRuleTest {

    @Test
    fun rejectsBlankUrl() {
        val result = BaseUrlRule.normalize("   ")
        assertTrue(result is BaseUrlRule.Result.Rejected)
    }

    @Test
    fun prependsHttpsAndStripsTrailingSlash() {
        val result = BaseUrlRule.normalize("nas.tailnet.ts.net/")
        assertEquals(BaseUrlRule.Result.Ok("https://nas.tailnet.ts.net"), result)
    }

    @Test
    fun acceptsExplicitHttpsUrlWithPath() {
        val result = BaseUrlRule.normalize("https://nas.tailnet.ts.net/app/")
        assertEquals(BaseUrlRule.Result.Ok("https://nas.tailnet.ts.net/app"), result)
    }

    @Test
    fun rejectsQueryOrFragment() {
        assertTrue(BaseUrlRule.normalize("https://nas.tailnet.ts.net?foo=bar") is BaseUrlRule.Result.Rejected)
        assertTrue(BaseUrlRule.normalize("https://nas.tailnet.ts.net#section") is BaseUrlRule.Result.Rejected)
    }

    @Test
    fun rejectsCleartextHttpInRelease() {
        assertTrue(BaseUrlRule.normalize("http://localhost:8080", allowDebugCleartext = false) is BaseUrlRule.Result.Rejected)
        assertTrue(BaseUrlRule.normalize("http://127.0.0.1:8080", allowDebugCleartext = false) is BaseUrlRule.Result.Rejected)
        assertTrue(BaseUrlRule.normalize("http://10.0.2.2:8080", allowDebugCleartext = false) is BaseUrlRule.Result.Rejected)
    }

    @Test
    fun allowsLocalCleartextHttpInDebug() {
        assertEquals(
            BaseUrlRule.Result.Ok("http://localhost:8080"),
            BaseUrlRule.normalize("http://localhost:8080/", allowDebugCleartext = true),
        )
        assertEquals(
            BaseUrlRule.Result.Ok("http://127.0.0.1:8080"),
            BaseUrlRule.normalize("http://127.0.0.1:8080", allowDebugCleartext = true),
        )
        assertEquals(
            BaseUrlRule.Result.Ok("http://10.0.2.2:8080"),
            BaseUrlRule.normalize("http://10.0.2.2:8080", allowDebugCleartext = true),
        )
    }

    @Test
    fun rejectsNonLocalCleartextEvenInDebug() {
        assertTrue(BaseUrlRule.normalize("http://nas.tailnet.ts.net", allowDebugCleartext = true) is BaseUrlRule.Result.Rejected)
        assertTrue(BaseUrlRule.normalize("http://192.168.1.10:8080", allowDebugCleartext = true) is BaseUrlRule.Result.Rejected)
    }
}
