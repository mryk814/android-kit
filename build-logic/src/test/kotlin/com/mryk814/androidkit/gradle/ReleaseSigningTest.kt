package com.mryk814.androidkit.gradle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ReleaseSigningTest {
    private val base = File("/work/app-root")
    private val home = File("/home/me")

    private fun props(vararg pairs: Pair<String, String>): (String) -> String? = mapOf(*pairs)::get

    private val allFour = arrayOf(
        "androidkit.signing.awai.storeFile" to "~/keys/awai.jks",
        "androidkit.signing.awai.storePassword" to "store-pw",
        "androidkit.signing.awai.keyAlias" to "awai",
        "androidkit.signing.awai.keyPassword" to "key-pw",
    )

    @Test
    fun readsAllFourValuesForTheApp() {
        val result = ReleaseSigning.resolve("awai", props(*allFour), base, home)
        result as ReleaseSigning.Resolution.Complete
        assertEquals(File(home, "keys/awai.jks"), result.storeFile)
        assertEquals("store-pw", result.storePassword)
        assertEquals("awai", result.keyAlias)
        assertEquals("key-pw", result.keyPassword)
    }

    @Test
    fun listsOnlyMissingPropertyNamesAndTreatsBlankAsMissing() {
        val result = ReleaseSigning.resolve(
            "awai",
            props(allFour[0], allFour[2], "androidkit.signing.awai.keyPassword" to "  "),
            base,
            home,
        )
        assertEquals(
            ReleaseSigning.Resolution.Missing(
                listOf("androidkit.signing.awai.storePassword", "androidkit.signing.awai.keyPassword"),
            ),
            result,
        )
    }

    @Test
    fun doesNotReadAnotherAppsValues() {
        val result = ReleaseSigning.resolve("yamabiko", props(*allFour), base, home)
        assertTrue(result is ReleaseSigning.Resolution.Missing)
    }

    @Test
    fun resolvesRelativeStoreFileFromRootProject() {
        val values = allFour.toMutableList().apply { this[0] = this[0].first to "signing/release.jks" }
        val result = ReleaseSigning.resolve("awai", props(*values.toTypedArray()), base, home)
        assertEquals(File(base, "signing/release.jks"), (result as ReleaseSigning.Resolution.Complete).storeFile)
    }

    @Test
    fun neverPrintsPasswords() {
        val text = ReleaseSigning.resolve("awai", props(*allFour), base, home).toString()
        assertFalse(text.contains("store-pw"))
        assertFalse(text.contains("key-pw"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsAppNamesThatBreakPropertyNames() {
        ReleaseSigning.resolve("Awai.phone", props(), base, home)
    }

    @Test
    fun stopsOnlyTasksThatProduceReleaseArtifacts() {
        listOf("packageRelease", "packageProdRelease", "signReleaseBundle", "signProdReleaseBundle")
            .forEach { assertTrue(it, ReleaseSigning.isReleasePackagingTask(it)) }
        listOf("packageDebug", "packageReleaseResources", "compileReleaseKotlin", "lintRelease", "assembleDebug")
            .forEach { assertFalse(it, ReleaseSigning.isReleasePackagingTask(it)) }
    }
}
