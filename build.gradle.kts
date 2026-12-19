import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.credentials.PasswordCredentials
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication

// AGP 9 は Kotlin を内蔵するため org.jetbrains.kotlin.android は適用しない。
plugins {
    id("com.android.library") version "9.5.3" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
}

val kitGroup = providers.gradleProperty("kitGroup").orElse("com.mryk814.androidkit").get()
val kitVersion = providers.gradleProperty("kitVersion").orElse("0.1.0-SNAPSHOT").get()

subprojects {
    group = kitGroup
    version = kitVersion

    // :core-network・:core-sync・:core-ui の共通 Android/Gradle 設定（Convention Plugin の代わりに
    // ルート 1 箇所で当てる）。compileSdk・minSdk・Java 17・Maven 公開（release + sources）と
    // GitHub Packages の置き場をここに集約し、各モジュールは namespace・固有設定・依存だけを書く。
    val module = this
    module.pluginManager.withPlugin("com.android.library") {
        module.pluginManager.apply("maven-publish")
        module.extensions.configure<LibraryExtension> {
            compileSdk {
                version = release(37) {
                    minorApiLevel = 1
                }
            }
            defaultConfig {
                minSdk = 26
            }
            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_17
                targetCompatibility = JavaVersion.VERSION_17
            }
            publishing {
                singleVariant("release") {
                    withSourcesJar()
                }
            }
        }
        module.afterEvaluate {
            module.extensions.configure<PublishingExtension> {
                publications {
                    register("release", MavenPublication::class.java) {
                        groupId = module.group.toString()
                        artifactId = module.name
                        version = module.version.toString()
                        from(module.components.getByName("release"))
                    }
                }
                repositories {
                    maven {
                        name = "GitHubPackages"
                        url = module.uri("https://maven.pkg.github.com/mryk814/android-kit")
                        credentials(PasswordCredentials::class.java)
                    }
                }
            }
        }
        // :syncKotoba が両方の写しを更新してから色のリソースを作り直す。
        tasks.matching { it.name == "generateIshouResources" }.configureEach {
            mustRunAfter(":core-ui:syncIshouTokens", ":core-sync:syncOkuri")
        }
    }
}

// kotoba の正本（tokens.json と okuri/status.tsv）の写し直しと照合は、ここに1つずつまとめる。
// gh の認証が要るので、どちらも --no-configuration-cache で実行する。
tasks.register("syncKotoba") {
    group = "kotoba"
    description = "kotoba main から tokens.json と okuri/status.tsv を写し直し、色のリソースも作り直す。gh の認証が要る。"
    dependsOn(":core-ui:syncIshouTokens", ":core-sync:syncOkuri", ":core-ui:generateIshouResources")
}

tasks.register("checkKotobaUpstream") {
    group = "kotoba"
    description = "kotoba main と tokens.json・okuri/status.tsv の写しが同じかを確かめる。gh の認証が要る。"
    dependsOn(":core-ui:checkIshouTokensUpstream", ":core-sync:checkOkuriUpstream")
}
