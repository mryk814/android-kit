package com.mryk814.androidkit.gradle

import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.provider.Property

/**
 * アプリ側の設定:
 * ```
 * plugins { id("com.mryk814.androidkit.release-signing") }
 * androidKitSigning { app = "awai" }
 * ```
 */
abstract class ReleaseSigningExtension {
    /** Gradle プロパティ名の `<app>` の部分。PC 全体の gradle.properties でアプリを分ける。 */
    abstract val app: Property<String>

    /** 値が足りない時、release の APK / AAB を作るタスクを止めるか（既定は止める）。 */
    abstract val requireOnRelease: Property<Boolean>
}

/**
 * release ビルド型に `release` 署名設定を作って当てる。値の読み方は [ReleaseSigning]。
 * 値が足りない時は署名設定を作らず、release の成果物を作る時にだけ止める（debug・テスト・lint は通す）。
 */
class ReleaseSigningPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val extension = project.extensions.create("androidKitSigning", ReleaseSigningExtension::class.java)
        extension.requireOnRelease.convention(true)

        project.pluginManager.withPlugin("com.android.application") {
            val components = project.extensions.getByType(ApplicationAndroidComponentsExtension::class.java)
            // finalizeDsl はビルドスクリプトを読み終えた後、AGP が DSL を固める前に呼ばれる。
            // ここなら androidKitSigning { app = ... } の値を読んでから署名設定を足せる。
            components.finalizeDsl { android ->
                val app = extension.app.orNull
                    ?: throw GradleException("androidKitSigning { app = \"<アプリ名>\" } を書く。")
                val resolution = ReleaseSigning.resolve(
                    app = app,
                    lookup = { name -> project.providers.gradleProperty(name).orNull },
                    baseDir = project.rootDir,
                )
                when (resolution) {
                    is ReleaseSigning.Resolution.Complete -> {
                        val config = android.signingConfigs.maybeCreate("release").apply {
                            storeFile = resolution.storeFile
                            storePassword = resolution.storePassword
                            keyAlias = resolution.keyAlias
                            keyPassword = resolution.keyPassword
                        }
                        android.buildTypes.getByName("release").signingConfig = config
                    }
                    is ReleaseSigning.Resolution.Missing -> {
                        if (extension.requireOnRelease.get()) {
                            val message = ReleaseSigning.missingMessage(app, resolution.propertyNames)
                            project.tasks.configureEach {
                                if (ReleaseSigning.isReleasePackagingTask(name)) {
                                    doFirst { throw GradleException(message) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
