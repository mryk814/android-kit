# android-kit

個人 Android アプリ群（`teqtek` / `awai` / `irodori` / `Nemorium` 等）で共通利用する最小3モジュール構成の Android ライブラリ基盤です。

- Group: `com.mryk814.androidkit`
- Version: `0.1.0-SNAPSHOT`（`-PkitVersion=...` で上書き可能）
- Toolchain: Gradle 9.6.1 / AGP 9.3.1 / Kotlin Compose 2.3.20 / Compose BOM 2026.06.01 / `minSdk = 26` / `compileSdk = 37` / Java 17

## モジュール構成と責務

### 1. `:core-network` (`com.mryk814.androidkit.network`)
通信・接続先検証・認証トークン保護・疎通確認の共通部品。
- `BaseUrlRule`: Tailscale HTTPS を強制し、debug 限定で `localhost` / `127.0.0.1` / `10.0.2.2` の平文 HTTP を許可
- `ServerConfig`: `baseUrl` / `token` / `extraHeaders`（将来の Cloudflare Access ヘッダ等も差し込み可能）
- `TokenCipher`: Android Keystore（AES-GCM 256bit）による API トークン暗号化・復号（`keyAlias` はアプリごとに指定可能）
- `KitHttpClient`: タイムアウト・`User-Agent`・共通ヘッダ付きの `OkHttpClient` ビルダー（既定でリダイレクトを追わない）
- `NetworkError`: `Offline` / `Timeout` / `Unauthorized` / `ClientError` / `ServerError` / `Unknown` の統一分類
- `ConnectionChecker`: `/healthz` → 認証確認エンドポイントの2段階疎通チェック（Cloudflare Access のログイン画面への転送は `Unauthorized`）

### 2. `:core-sync` (`com.mryk814.androidkit.sync`)
オフライン前提の書き込み（Outbox）と冪等性・再送スケジューリングの共通部品。
- `UuidV7`: RFC 9562 準拠の時刻順 UUIDv7 生成・時刻抽出
- `OutboxPolicy`: `X-Idempotency-Key` 定数、`State` (`PENDING` / `SENT` / `FAILED`)、`Outcome` (`Delivered` / `Retry` / `Failed`)、HTTP ステータス分類（`DELETE` の 404 冪等扱い、408/429/5xx/null リトライ、409 conflict、その他 4xx 非ブロッキング退避）
- `OutboxWorkScheduler`: WorkManager の `OneTimeWorkRequest`（`NetworkType.CONNECTED`、`APPEND_OR_REPLACE`、指数バックオフ、初回待ち時間指定可）の共通登録ヘルパー

### 3. `:core-ui` (`com.mryk814.androidkit.ui`)
`kotoba/ishou/tokens.css` 準拠の「紙と墨と印」テーマ・用語表と、任意のテーマ（`irodori` の暗室ダークテーマ等）でも破綻しない `MaterialTheme.colorScheme` ベースの共通 Compose パーツ。
- `IshouColors` / `IshouPresets` / `IshouTheme`: 昼＝和紙（`Washi`）、夜＝藍染紙（`Aizome`、正本の夜）、夜＝墨（`Sumi`、正本の外）プリセット＋`toolColor` スロット＋意味の印（`wish` / `heard` / `like`）。`IshouTheme(colors = ...)` で `copy` した組もそのまま当てられる
- `IshouLabels`: 「未送信」「届いた」「受け取られなかった」「送り直す」「つながらない」等の共通語彙定数
- `OfflineStatusBanner` / `UnsentOutboxBanner` / `RetryableErrorCard` / `ConnectionDiagnosticsSection`

### 意匠トークン（`kotoba/ishou/tokens.json`）を写し直す

色と用語の正本は kotoba の `ishou/tokens.json`。`core-ui/ishou/tokens.json` がその写しで、写し元は `core-ui/ishou/upstream.properties`（kotoba の PR がマージされたら `ref` を `main` に戻す）。

```bash
./gradlew :core-ui:checkIshouTokensUpstream   # 正本と写しが同じか（gh の認証が要る）
./gradlew :core-ui:syncIshouTokens            # 正本から写し直す
./gradlew :core-ui:testDebugUnitTest          # 写しと Kotlin の食い違いを IshouTokensSyncTest が列挙する
```

- 写し直した後に落ちたテストが、直す場所を `--color-ink: 正本は #..., Kotlin は #...` の形で示す。`IshouTheme.kt` の値を直す。
- 正本に新しいトークンが増えると「Kotlin に対応先が無い」で落ちる。`IshouColors` に足すか、テストの `notMapped` に写さない理由を書く。
- 正本と分かって違えている値はテストの `knownDarkDeviations` にある。正本が直って一致すると「knownDeviations から外す」で落ちる。
- CI は正本（private の kotoba）を読めないので、写しと Kotlin の食い違いだけを見る。正本との比較は手元で行う。

### `build-logic`（アプリ側の Gradle プラグイン）
- `com.mryk814.androidkit.release-signing`: リリース署名の値を Gradle プロパティ `androidkit.signing.<app>.*` だけから読み、release ビルド型に当てる。書き方と各アプリの移行手順は [docs/release-signing.md](docs/release-signing.md)

## 利用方法

### ローカル複合ビルド（`includeBuild`）で参照する

利用側アプリの `settings.gradle.kts`:

```kotlin
includeBuild("../android-kit")
```

利用側モジュールの `build.gradle.kts`:

```kotlin
dependencies {
    implementation("com.mryk814.androidkit:core-network:0.1.0-SNAPSHOT")
    implementation("com.mryk814.androidkit:core-sync:0.1.0-SNAPSHOT")
    implementation("com.mryk814.androidkit:core-ui:0.1.0-SNAPSHOT")
}
```

### GitHub Packages から参照する

利用側アプリの `settings.gradle.kts`（認証情報は `~/.gradle/gradle.properties` や環境変数に設定）:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven {
            url = uri("https://maven.pkg.github.com/mryk814/android-kit")
            credentials {
                username = providers.gradleProperty("gpr.user").orElse(System.getenv("GITHUB_ACTOR") ?: "").get()
                password = providers.gradleProperty("gpr.key").orElse(System.getenv("GITHUB_TOKEN") ?: "").get()
            }
        }
    }
}
```

利用側モジュールの `build.gradle.kts`:

```kotlin
dependencies {
    implementation("com.mryk814.androidkit:core-network:0.1.0")
    implementation("com.mryk814.androidkit:core-sync:0.1.0")
    implementation("com.mryk814.androidkit:core-ui:0.1.0")
}
```

## 検証コマンド

```bash
./gradlew testDebugUnitTest assembleDebug
./gradlew -p build-logic test
```
