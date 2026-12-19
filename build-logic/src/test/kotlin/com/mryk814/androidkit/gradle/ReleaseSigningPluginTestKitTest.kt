package com.mryk814.androidkit.gradle

import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Properties

/**
 * 実際の Gradle 実行でプラグインの適用と失敗の範囲を確かめる。
 * 最小の Android アプリを一時ディレクトリに作り、AGP 9.5.3 とこのプラグインを当てる。
 * パスワードは試験用の架空値だけを使い、出力に出ないことを併せて確かめる。
 */
class ReleaseSigningPluginTestKitTest {
    private val app = "testapp"
    private val storePassword = "TEST_STORE_PASSWORD_VALUE"
    private val keyPassword = "TEST_KEY_PASSWORD_VALUE"
    private val createdProjects = mutableListOf<File>()

    @After
    fun deleteTestProjects() {
        createdProjects.forEach(::deleteWithRetries)
        createdProjects.clear()
    }

    @Test
    fun allFourPropertiesConfigureReleaseSigningConfig() {
        val projectDir = createProject()
        val result = runner(
            projectDir,
            ":app:verifyReleaseSigning",
            property("storeFile", "test-release.jks"),
            property("storePassword", storePassword),
            property("keyAlias", "test-key-alias"),
            property("keyPassword", keyPassword),
        ).build()

        assertEquals(TaskOutcome.SUCCESS, result.task(":app:verifyReleaseSigning")?.outcome)
        assertTrue(result.output, result.output.contains("release signingConfig applied"))
        assertFalse(result.output, result.output.contains(storePassword))
        assertFalse(result.output, result.output.contains(keyPassword))
    }

    @Test
    fun missingPropertiesLetDebugTestAndLintPassButFailReleaseApkAndAab() {
        val projectDir = createProject()

        val debug = runner(
            projectDir,
            ":app:assembleDebug",
            ":app:testDebugUnitTest",
            ":app:lintDebug",
        ).build()
        listOf(":app:assembleDebug", ":app:testDebugUnitTest", ":app:lintDebug").forEach { task ->
            assertEquals(task, TaskOutcome.SUCCESS, debug.task(task)?.outcome)
        }

        val releaseApk = runner(projectDir, ":app:assembleRelease").buildAndFail()
        assertEquals(TaskOutcome.FAILED, releaseApk.task(":app:packageRelease")?.outcome)
        assertMissingMessageListsAllFour(releaseApk.output)

        val releaseAab = runner(projectDir, ":app:bundleRelease").buildAndFail()
        assertEquals(TaskOutcome.FAILED, releaseAab.task(":app:signReleaseBundle")?.outcome)
        assertMissingMessageListsAllFour(releaseAab.output)
    }

    @Test
    fun blankAndMissingItemsFailReleaseWithNamesOnlyAndNeverPrintValues() {
        val projectDir = createProject()
        val result = runner(
            projectDir,
            ":app:assembleRelease",
            property("storePassword", storePassword),
            property("keyAlias", "   "),
            property("keyPassword", keyPassword),
        ).buildAndFail()

        assertEquals(TaskOutcome.FAILED, result.task(":app:packageRelease")?.outcome)
        val output = result.output
        assertTrue(output, output.contains("リリース署名の値が足りない（$app）"))
        assertTrue(output, output.contains(propertyName("storeFile")))
        assertTrue(output, output.contains(propertyName("keyAlias")))
        assertFalse(output, output.contains(propertyName("storePassword")))
        assertFalse(output, output.contains(propertyName("keyPassword")))
        assertFalse(output, output.contains(storePassword))
        assertFalse(output, output.contains(keyPassword))
    }

    private fun assertMissingMessageListsAllFour(output: String) {
        assertTrue(output, output.contains("リリース署名の値が足りない（$app）"))
        listOf("storeFile", "storePassword", "keyAlias", "keyPassword").forEach { item ->
            assertTrue(output, output.contains(propertyName(item)))
        }
        assertFalse(output, output.contains(storePassword))
        assertFalse(output, output.contains(keyPassword))
    }

    private fun runner(projectDir: File, vararg args: String): GradleRunner =
        GradleRunner.create()
            .withProjectDir(projectDir)
            .withArguments(args.toList())

    private fun property(item: String, value: String): String =
        "-P${propertyName(item)}=$value"

    private fun propertyName(item: String): String = "androidkit.signing.$app.$item"

    private fun createProject(): File {
        // JUnit の TemporaryFolder（%TEMP%\junit...）配下だと AAPT が stableIds.txt を開けず
        // 落ちたため、ビルドディレクトリの下に作る（FAILURES.md）。
        val baseDir = File("build/testkit-projects").apply { mkdirs() }
        val projectDir = File(baseDir, "release-signing-${System.nanoTime()}").apply { mkdirs() }
        createdProjects += projectDir
        val pluginClasspath = pluginUnderTestClasspath().joinToString(", ") { file ->
            "'" + file.absolutePath.replace('\\', '/').replace("'", "\\'") + "'"
        }
        projectDir.resolve("settings.gradle.kts").writeText(
            """
            pluginManagement {
                repositories {
                    google()
                    mavenCentral()
                    gradlePluginPortal()
                }
            }
            dependencyResolutionManagement {
                repositories {
                    google()
                    mavenCentral()
                }
            }
            rootProject.name = "release-signing-test"
            include(":app")
            """.trimIndent(),
        )
        projectDir.resolve("build.gradle").writeText("")
        val appDir = projectDir.resolve("app")
        val manifest = appDir.resolve("src/main/AndroidManifest.xml")
        manifest.parentFile.mkdirs()
        manifest.writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                <application android:label="Release signing test" />
            </manifest>
            """.trimIndent(),
        )
        val smokeTest = appDir.resolve("src/test/java/com/example/signingtest/SmokeTest.java")
        smokeTest.parentFile.mkdirs()
        smokeTest.writeText(
            """
            package com.example.signingtest;

            import org.junit.Test;
            import static org.junit.Assert.assertTrue;

            public class SmokeTest {
                @Test
                public void passes() {
                    assertTrue(true);
                }
            }
            """.trimIndent(),
        )
        appDir.resolve("build.gradle").writeText(
            """
            buildscript {
                repositories {
                    google()
                    mavenCentral()
                }
                dependencies {
                    classpath 'com.android.tools.build:gradle:9.5.3'
                    classpath files($pluginClasspath)
                }
            }
            apply plugin: 'com.android.application'
            apply plugin: 'com.mryk814.androidkit.release-signing'

            android {
                namespace 'com.example.signingtest'
                compileSdk {
                    version = release(37) {
                        minorApiLevel = 1
                    }
                }
                defaultConfig {
                    applicationId 'com.example.signingtest'
                    minSdk 26
                    targetSdk 37
                    versionCode 1
                    versionName '1.0'
                }
            }

            androidKitSigning {
                app = '$app'
            }

            dependencies {
                testImplementation 'junit:junit:4.13.2'
            }

            tasks.register('verifyReleaseSigning') {
                doLast {
                    def release = android.buildTypes.getByName('release')
                    def signing = release.signingConfig
                    assert signing != null : 'release signingConfig is not set'
                    assert signing.name == 'release' : 'unexpected signingConfig name: ' + signing.name
                    assert signing.storeFile != null && signing.storeFile.name == 'test-release.jks' : 'unexpected storeFile: ' + signing.storeFile?.name
                    assert signing.storePassword == '$storePassword' : 'storePassword not applied'
                    assert signing.keyAlias == 'test-key-alias' : 'keyAlias not applied'
                    assert signing.keyPassword == '$keyPassword' : 'keyPassword not applied'
                    println('release signingConfig applied: name=' + signing.name + ' storeFile=' + signing.storeFile?.name + ' keyAlias=' + signing.keyAlias)
                }
            }
            """.trimIndent(),
        )
        return projectDir
    }

    private fun pluginUnderTestClasspath(): List<File> {
        val properties = Properties()
        val stream = javaClass.classLoader.getResourceAsStream("plugin-under-test-metadata.properties")
            ?: error("plugin-under-test-metadata.properties is not on the test classpath")
        stream.use { properties.load(it) }
        val path = properties.getProperty("implementation-classpath")
            ?: error("implementation-classpath is missing from plugin-under-test-metadata.properties")
        return path.split(File.pathSeparator).map(::File)
    }

    private fun deleteWithRetries(dir: File) {
        repeat(20) {
            if (!dir.exists()) return
            dir.walkBottomUp().forEach { if (it.isFile) it.setWritable(true) }
            if (dir.deleteRecursively()) return
            Thread.sleep(250)
        }
    }
}
