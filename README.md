# android-kit

個人 Android アプリ群（`teqtek` / `awai` / `irodori` / `Nemorium` 等）で共通利用する最小3モジュール構成の Android ライブラリ基盤です。

- Group: `com.mryk814.androidkit`
- Version: `0.1.0-SNAPSHOT`（`-PkitVersion=...` で上書き可能）
- Toolchain: Gradle 9.9.3 / AGP 9.5.3 / Kotlin Compose 2.5.0 / Compose BOM 2026.12.00 / `minSdk = 26` / `compileSdk` 37.1 / Java 17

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
- `OutboxPolicy`: `X-Idempotency-Key` 定数、`State` (`PENDING` / `SENT` / `NEEDS_FIX` / `FAILED`)、`Outcome` (`Delivered` / `Retry` / `NeedsFix` / `Failed`)。送れなかった理由は kotoba の `okuri/status.tsv` の3分類（つながったら送る＝null・408・429・5xx／直すと送れる＝401・403・404・3xx／受け取られなかった＝400・409・413・422 とほかの 4xx）。応答にアプリ自身の印があれば、その答え（`appVerdict`）が勝つ（`DELETE` への印つき 404 を届いたにする等）
- `OutboxWorkScheduler`: WorkManager の `OneTimeWorkRequest`（`NetworkType.CONNECTED`、`APPEND_OR_REPLACE`、指数バックオフ、初回待ち時間指定可）の共通登録ヘルパー

### 3. `:core-ui` (`com.mryk814.androidkit.ui`)
`kotoba/ishou/tokens.css` 準拠の「紙と墨と印」テーマ・用語表と、任意のテーマ（`irodori` の暗室ダークテーマ等）でも破綻しない `MaterialTheme.colorScheme` ベースの共通 Compose パーツ。
- `IshouColors` / `IshouPresets` / `IshouTheme`: 昼＝和紙（`Washi`）、夜＝藍染紙（`Aizome`、正本の夜）、夜＝墨（`Sumi`、正本の外）プリセット＋`toolColor` スロット＋意味の印（`wish` / `heard` / `like`）。`IshouTheme(colors = ...)` で `copy` した組もそのまま当てられる
- `IshouLabels`: 「未送信」「届いた」「受け取られなかった」「送り直す」「つながらない」等の共通語彙定数
- `OfflineStatusBanner` / `UnsentOutboxBanner` / `RetryableErrorCard` / `ConnectionDiagnosticsSection`

### 意匠トークン（`kotoba/ishou/tokens.json`）を写し直す

色と用語の正本は kotoba の `ishou/tokens.json`。`core-ui/ishou/tokens.json` がその写しで、写し元は `core-ui/ishou/upstream.properties`（`ref` は kotoba の `main`）。

```bash
./gradlew --no-configuration-cache :core-ui:checkIshouTokensUpstream  # gh の認証が要る
./gradlew --no-configuration-cache :core-ui:syncIshouTokens           # 正本から写し直す
./gradlew :core-ui:generateIshouResources    # 写しから色のリソース（res/values*/ishou_colors.xml）を作り直す
./gradlew :core-ui:testDebugUnitTest          # 写しと Kotlin の食い違いを IshouTokensSyncTest が列挙する
```

- 写し直した後に落ちたテストが、直す場所を `--color-ink: 正本は #..., Kotlin は #...` の形で示す。`IshouTheme.kt` の値を直す。
- 正本に新しいトークンが増えると「Kotlin に対応先が無い」で落ちる。`IshouColors` に足すか、テストの `notMapped` に写さない理由を書く。
- 正本の修正を待つ間だけ違えておく夜の値は、テストの `knownDarkDeviations` に置く。正本が直って一致すると「knownDeviations から外す」で落ちる。
- 色のリソース（`core-ui/src/main/res/values/ishou_colors.xml` と `values-night/`）は写しから作った物で、手で直さない。作り直し忘れは `checkIshouResources` が `preBuild` の前に落とす（CI・publish・アプリの複合ビルドのどれでも）。kotoba の `tokens.css` に寸法のトークンは無いので、作るのは色だけ。
- CI は正本（private の kotoba）を読めないので、写しと Kotlin の食い違いだけを見る。正本との比較は手元か、下の「kotoba との照合」のワークフローで行う。

### アプリで色を使う（手で写さない）

アプリは kotoba の色を自分の `colors.xml` や Kotlin に写さず、`:core-ui` に頼って引く。写しが無ければ、ずれる場所も無い。

1. `implementation("com.mryk814.androidkit:core-ui:<版>")` を足す（つなぎ方は下の「利用方法」）。
2. Compose の画面は `IshouTheme`（昼は `IshouPresets.Washi`、夜は `IshouPresets.Aizome`）と `IshouColors` を使う。アプリ固有の色は `toolColor` か `copy` で足す。
3. XML（`themes.xml` の窓の背景・状態バー、時計、通知、ウィジェット）は `@color/ishou_paper`・`@color/ishou_ink` のように引く。夜は `values-night` が自動で当たる。Kotlin から引く時は `com.mryk814.androidkit.ui.R.color.ishou_ink`（`nonTransitiveRClass` のため）。名前は `--color-xxx` → `ishou_xxx`、`--iro-xxx` → `ishou_iro_xxx`。
4. アプリの手写しの共通色（`colors.xml` の同じ値、`Color(0xFF...)`）を消す。アプリ固有の色（irodori の暗い配色、awai-iro など）は残してよい。
5. kotoba が変わったら、android-kit を写し直して版を出し、アプリの `androidKitVersion` を上げる。手元の複合ビルド（隣の `android-kit` の clone）では、版に関わらず android-kit の main の色が当たる。

### 送れなかった理由の表（`kotoba/okuri/status.tsv`）を写し直す

`core-sync/okuri/` が kotoba の表の写し（`status.tsv` と `MANIFEST`）。写すのは kotoba の `kotoba-copy`。

```bash
# kotoba の clone の一番上で
go run ./cmd/kotoba-copy -set okuri -to ../android-kit/core-sync/okuri
# android-kit で
./gradlew :core-sync:testDebugUnitTest   # OutboxPolicyTableTest が表の全行で OutboxPolicy.classify を照合する
./gradlew --no-configuration-cache :core-sync:checkOkuriUpstream  # gh の認証が要る
```

- 表に新しい返事や分け方が増えると、`OutboxPolicyTableTest` が「知らない」で落ちる。`OutboxPolicy.classify` と試験の対応に足す。
- 写しは手で直さない（`MANIFEST` の sha256 と合わないと落ちる）。

### kotoba との照合（`kotoba-upstream.yml`）

上の2つの写しが kotoba main と同じかを、main への push・毎朝の定時・手動で流す。落ちたら、上の手順で写し直す。

- 初めに一度だけ、本人が secret `KOTOBA_READ_TOKEN` を足す：GitHub の Settings → Developer settings → Fine-grained tokens で、Repository access を `mryk814/kotoba` だけ、Permissions を Contents: Read-only にして作り、android-kit の Settings → Secrets and variables → Actions に置く。無いとこのワークフローは落ちる（黙って通さない）。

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

## パッケージを公開する側の資格情報

GitHub Actions では既存の actor / トークンを公開時だけ Gradle に渡す。手元から公開する場合は、Gradle ユーザーホームの `gradle.properties` に `GitHubPackagesUsername` / `GitHubPackagesPassword` を設定するか、対応する `ORG_GRADLE_PROJECT_` 付き環境変数を使う。旧 `gpr.user` / `gpr.key` からの切り替えは公開側だけで、上の利用側アプリの設定は変更不要。

## 検証コマンド

Configuration cache は通常のビルドで既定有効。`gh` で正本を照合・同期するタスクは、上記のとおり `--no-configuration-cache` で実行する。

```bash
./gradlew --configuration-cache testDebugUnitTest assembleDebug lintDebug
./gradlew --configuration-cache -p build-logic test
```
