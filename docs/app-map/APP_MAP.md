<!-- 生成物。手で直さない。正本は docs/app-map/map.yaml、作り直しは env-map app render -->
# android-kit アプリ内の地図

> インタラクティブな見取り図は `docs/app-map/app-map.html`、標準の Mermaid 設計図（構成図・DFD・ER図・シーケンス図）は [DIAGRAMS.md](DIAGRAMS.md)。ここはスマホ・AI 向けのテキスト要約。正本は `docs/app-map/map.yaml`。

リポジトリ: `mryk814/android-kit` ・ 計測日: 2026-12-15 (`16020dd`) ・ 箱 13・線 18（迂回 0・途切れ 1）

## 前回からの差分

- 初回スナップショット（次回以降の `probe` / `check` から前回差分を表示します）。

## いま気にすること

- **迂回・ルール違反 (0)**: なし
- **途切れ・未開通 (1)**: 利用側 Android アプリ群 → 署名プラグイン未移行(0アプリ)
- **肥大ファイル（上位） (20)**: IshouTheme.kt（259行 / 5関数）、ConnectionCheckerTest.kt（186行 / 14関数）、IshouResources.kt（148行 / 7関数）、IshouTokensSyncTest.kt（146行 / 9関数）
- **鮮度・推測・枯れ (3)**: \[推測\] 正本 mryk814/kotoba（外部）、\[推測\] GitHub Packages（Maven）

- **確からしさが「推測（inferred）」の項目 (8)**: 正本 mryk814/kotoba（外部）、GitHub Packages（Maven）、端末 Keystore・ローカル署名鍵、consumer-apps → github-packages（CIで固定版AARを引く）、意匠トークン正本（ishou/tokens.json）、送出分類表正本（okuri/status.tsv）、公開 AAR・Gradle プラグイン成果物、端末 Keystore 鍵・ローカル署名プロパティ

## ゴールデン・パス健全度

健全率: **2 / 3 (67%)**

| 体験パス | 対象 | 状態 | 気になる点 |
|---|:-:|---|---|
| v\* タグで共通ライブラリを公開しアプリ CI へ届ける | ゴールデン | [健全] | — |
| kotoba の意匠・送出規約の変更を取り込む | ゴールデン | [健全] | — |
| オフライン書き込みを Outbox 再送し疎通・失敗を診断する | ゴールデン | [迂回あり] | 3. 2段階疎通チェックと暗号化トークンで通信: 本物の Cloudflare Access での実戦検証が awai#231 待ちで保留中（#3） / 4. 未送信バナーと診断セクションで本人へ通知: UnsentOutboxBanner の実アプリ画面での見た目・件数表示確認が未完了（#3） |
| 全アプリのリリース署名を 1 方式へ移行する | 補助 | **[途切れ]** | 1. 利用側アプリへ署名プラグインを適用: 途切れ (5 アプリ（nemorium / awai / tasken / yamabiko / teqtek）すべて未移行（#1・#3）) / consumer-apps → build-logic: 途切れ (署名プラグイン未移行(0アプリ)) |

## 構成（4段見取り図）

### 1. 入口

| 箱 | 要約 | 実測（ファイル / 行 / 最大） | 鮮度・確からしさ | 根拠 |
|---|---|---|---|---|
| 利用側 Android アプリ群 | teqtek・irodori・yamabiko・nemorium・awai・tasuken が AAR とプラグインを参照 | 2 files / 35行（最大 21行） | コード確認 (2026-12-15) | [#1](https://github.com/mryk814/android-kit/issues/1), [#3](https://github.com/mryk814/android-kit/issues/3), `README.md`, `settings.gradle.kts`, `build.gradle.kts` |
| 手元開発・品質ゲート | PR 前の手元検証（configuration-cache＋lint）・kotoba 同期・v\* タグ push の入口 | 0 files | コード確認 (2026-12-15) | `AGENTS.md`, `FAILURES.md`, `gradle.properties` |

### 2. 関門と通信

| 箱 | 要約 | 実測（ファイル / 行 / 最大） | 鮮度・確からしさ | 根拠 |
|---|---|---|---|---|
| CI・公開・照合ワークフロー | 母艦 PC の self-hosted runner で動く CI・GitHub Packages 公開・毎朝 kotoba 照合 | 0 files | コード確認 (2026-12-15) | `ci.yml`, `publish.yml`, `kotoba-upstream.yml` |
| リリース署名 Gradle プラグイン | 全アプリの release 署名を androidkit.signing.&lt;app&gt;.\* 1 方式へ揃える Convention Plugin | 5 files / 305行（最大 87行） | コード確認 (2026-12-15) | [#1](https://github.com/mryk814/android-kit/issues/1), [#3](https://github.com/mryk814/android-kit/issues/3), `ReleaseSigningPlugin.kt`, `ReleaseSigning.kt`, `release-signing.md`, `ReleaseSigningTest.kt` |

### 3. アプリの仕事（正本ドメイン）

| 箱 | 要約 | 実測（ファイル / 行 / 最大） | 鮮度・確からしさ | 根拠 |
|---|---|---|---|---|
| :core-network（通信・疎通・鍵保護） | Tailscale HTTPS 検証・Keystore 暗号化・OkHttp 基盤・2段階疎通チェック | 10 files / 689行（最大 186行） | コード確認 (2026-12-15) | [#3](https://github.com/mryk814/android-kit/issues/3), `ConnectionChecker.kt`, `TokenCipher.kt`, `KitHttpClient.kt`, `BaseUrlRule.kt`, `ConnectionCheckerTest.kt`, `BaseUrlRuleTest.kt`, `NetworkErrorTest.kt` |
| :core-sync（Outbox・冪等性・再送） | UUIDv7・kotoba okuri 3分類の OutboxPolicy・WorkManager 再送スケジューラ | 7 files / 501行（最大 107行） | コード確認 (2026-12-15) | [#3](https://github.com/mryk814/android-kit/issues/3), `OutboxPolicy.kt`, `OutboxWorkScheduler.kt`, `UuidV7.kt`, `OutboxPolicyTableTest.kt`, `OutboxPolicyTest.kt`, `UuidV7Test.kt` |
| :core-ui（意匠テーマ・共通UI部品） | 「紙と墨と印」Compose テーマ・共通語彙定数・疎通診断・Outbox バナー | 8 files / 946行（最大 259行） | コード確認 (2026-12-15) | [#3](https://github.com/mryk814/android-kit/issues/3), `IshouTheme.kt`, `StatusBanners.kt`, `ConnectionDiagnosticsSection.kt`, `RetryableErrorCard.kt`, `IshouTokensSyncTest.kt`, `IshouThemeTest.kt` |

### 3. アプリの仕事（重い仕事・委任ワーカー）

| 箱 | 要約 | 実測（ファイル / 行 / 最大） | 鮮度・確からしさ | 根拠 |
|---|---|---|---|---|
| 意匠リソース生成・整合検査 | buildSrc の型付き Gradle タスクで tokens.json から色 XML を生成し preBuild 前に照合 | 3 files / 163行（最大 148行） | コード確認 (2026-12-15) | [#3](https://github.com/mryk814/android-kit/issues/3), `IshouResources.kt`, `build.gradle.kts`, `FAILURES.md` |

### 4. データの置き場

| 箱 | 要約 | 実測（ファイル / 行 / 最大） | 鮮度・確からしさ | 根拠 |
|---|---|---|---|---|
| 正本 mryk814/kotoba（外部） | 意匠トークン（ishou/tokens.json）と送出分類表（okuri/status.tsv）の唯一の正本 | 0 files | 推測 (2026-12-15) | [#3](https://github.com/mryk814/android-kit/issues/3), `upstream.properties`, `kotoba-upstream.yml` |
| リポジトリ内の正本写し | kotoba から写した tokens.json と okuri/status.tsv・MANIFEST（手編集禁止） | 0 files | コード確認 (2026-12-15) | `tokens.json`, `status.tsv`, `MANIFEST`, `IshouTokensSyncTest.kt`, `OutboxPolicyTableTest.kt` |
| 生成 Android 色リソース | tokens.json から自動生成して Git 管理する昼・夜の ishou\_colors.xml | 0 files | コード確認 (2026-12-15) | `ishou_colors.xml`, `ishou_colors.xml` |
| GitHub Packages（Maven） | core-network・core-sync・core-ui の AAR と release-signing プラグインの配布先 | 1 files / 57行（最大 57行） | 推測 (2026-12-15) | `publish.yml`, `build.gradle.kts`, `build.gradle.kts`, `build.gradle.kts`, `build.gradle.kts` |
| 端末 Keystore・ローカル署名鍵 | 実行時の Android Keystore（AES-GCM）とビルド時のローカル署名プロパティ（Git 管理外） | 0 files | 推測 (2026-12-15) | `TokenCipher.kt`, `release-signing.md` |

## 迂回・途切れの矢印

| 種類 | どこから → どこへ | ラベル | 理由 | 根拠・確からしさ |
|---|---|---|---|---|
| **途切れ** | 利用側 Android アプリ群 → リリース署名 Gradle プラグイン | 署名プラグイン未移行(0アプリ) | com.mryk814.androidkit.release-signing は実装・手順済みだが利用側5アプリの移行がまだ 0 件 | [#1](https://github.com/mryk814/android-kit/issues/1), [#3](https://github.com/mryk814/android-kit/issues/3), `release-signing.md`, `ReleaseSigningPlugin.kt` / コード確認 (2026-12-15) |

## データと一生（データライフサイクル）

| 棚 | 種別 | 置き場 | 取得・生成元 | 利用先 | 控えと寿命 |
|---|---|---|---|---|---|
| 意匠トークン正本（ishou/tokens.json） | 一次資産 | 正本 mryk814/kotoba（外部） | 正本 mryk814/kotoba（外部）(kotoba の tokens.css から export-tokens.cjs で生成) | 手元開発・品質ゲート(syncIshouTokens / checkIshouTokensUpstream で写し同期・照合) / CI・公開・照合ワークフロー(kotoba-upstream.yml が毎朝 main と差分比較) | 再生成不可 / GitHub private リポジトリ（mryk814/kotoba）でバージョン管理 / Git 履歴で永続保持 |
| 送出分類表正本（okuri/status.tsv） | 一次資産 | 正本 mryk814/kotoba（外部） | 正本 mryk814/kotoba（外部）(全アプリ共通の送出失敗3分類規約として管理) | 手元開発・品質ゲート(kotoba-copy -set okuri で core-sync/okuri へ写し直し) / CI・公開・照合ワークフロー(kotoba-upstream.yml が毎朝 main と差分比較) | 再生成不可 / GitHub private リポジトリ（mryk814/kotoba）でバージョン管理 / Git 履歴で永続保持 |
| 意匠トークン写し（core-ui/ishou/tokens.json） | 再構築可 | リポジトリ内の正本写し | 手元開発・品質ゲート(./gradlew --no-configuration-cache :core-ui:syncIshouTokens で正本から取得) | 意匠リソース生成・整合検査(GenerateIshouResources / CheckIshouResources の入力) / :core-ui（意匠テーマ・共通UI部品）(IshouTokensSyncTest が IshouTheme.kt との一致を検証) | 再生成可 / android-kit Git リポジトリにコミット / 正本更新ごとに上書き同期 |
| 送出分類表写し（core-sync/okuri） | 再構築可 | リポジトリ内の正本写し | 手元開発・品質ゲート(kotoba の go run ./cmd/kotoba-copy -set okuri で複製) | :core-sync（Outbox・冪等性・再送）(OutboxPolicyTableTest が全行で OutboxPolicy.classify を検証) | 再生成可 / android-kit Git リポジトリにコミット / 正本更新ごとに上書き同期 |
| 生成 Android 色リソース（ishou\_colors.xml） | 再構築可 | 生成 Android 色リソース | 意匠リソース生成・整合検査(./gradlew :core-ui:generateIshouResources で tokens.json から生成) | 利用側 Android アプリ群(XML テーマ・通知・時計・ウィジェットから @color/ishou\_\* で参照) / CI・公開・照合ワークフロー(checkIshouResources が preBuild 前に鮮度を検証) | 再生成可 / android-kit Git リポジトリにコミット / tokens.json 更新時に再生成して上書き |
| 公開 AAR・Gradle プラグイン成果物 | 再構築可 | GitHub Packages（Maven） | CI・公開・照合ワークフロー(publish.yml がテスト・lint 通過後に maven-publish で公開し POM 到達検証) | 利用側 Android アプリ群(各アプリの CI が androidKitVersion 指定で依存解決) | 再生成可 / タグから再ビルド可能（同一版の再公開は不可） / 公開済みバージョンは不変保持 |
| 端末 Keystore 鍵・ローカル署名プロパティ | 正本状態 | 端末 Keystore・ローカル署名鍵 | :core-network（通信・疎通・鍵保護）(TokenCipher がアプリ初回利用時に Android Keystore 鍵を生成) / 手元開発・品質ゲート(本人がローカル gradle.properties または環境変数へ署名鍵情報を設定) | :core-network（通信・疎通・鍵保護）(API トークンの暗号化・復号に使用) / リリース署名 Gradle プラグイン(ReleaseSigningPlugin が release APK/AAB 署名に使用) | 再生成不可 / リリース署名鍵は本人管理（鍵が変わると上書きインストール不可で端末データ消失） / 署名鍵はアプリ存続期間中ずっと同一鍵を維持 |

主なテーブル・1件ぶんの例:

- **意匠トークン正本（ishou/tokens.json）**（mryk814/kotoba（正本リポジトリのみ更新））: light/dark × color/iro の CSS 解決済み HEX（--color-paper, --color-ink 等） — テーブル: ishou/tokens.json
- **送出分類表正本（okuri/status.tsv）**（mryk814/kotoba（正本リポジトリのみ更新））: HTTP ステータス・アプリ印の有無 → retry / needs\_fix / failed の分類行 — テーブル: okuri/status.tsv
- **意匠トークン写し（core-ui/ishou/tokens.json）**（syncIshouTokens タスクのみ更新（手編集禁止）） ← 派生元: 意匠トークン正本（ishou/tokens.json）: light / dark 配色 JSON と upstream.properties 参照先 — テーブル: core-ui/ishou/tokens.json, core-ui/ishou/upstream.properties
- **送出分類表写し（core-sync/okuri）**（kotoba-copy のみ更新（MANIFEST SHA-256 で保護）） ← 派生元: 送出分類表正本（okuri/status.tsv）: status.tsv（29行）＋ MANIFEST（commit SHA と status.tsv の SHA-256） — テーブル: core-sync/okuri/status.tsv, core-sync/okuri/MANIFEST
- **生成 Android 色リソース（ishou\_colors.xml）**（GenerateIshouResources のみ更新（手編集禁止・preBuild 検査）） ← 派生元: 意匠トークン写し（core-ui/ishou/tokens.json）: &lt;color name="ishou\_paper"&gt;#...&lt;/color&gt;（values/ 昼・values-night/ 夜） — テーブル: values/ishou\_colors.xml, values-night/ishou\_colors.xml
- **公開 AAR・Gradle プラグイン成果物**（publish.yml（v\* タグ／手動のみ書き込み可）） ← 派生元: 生成 Android 色リソース（ishou\_colors.xml）, 送出分類表写し（core-sync/okuri）: com.mryk814.androidkit:{core-network,core-sync,core-ui,build-logic}:0.2.1 — テーブル: core-network AAR, core-sync AAR, core-ui AAR, release-signing plugin POM
- **端末 Keystore 鍵・ローカル署名プロパティ**（本人の端末・手元 PC のみ（Git 管理外））: Android Keystore alias（AES-GCM） / androidkit.signing.&lt;app&gt;.{storeFile,storePassword,keyAlias,keyPassword} — テーブル: AndroidKeyStore, gradle.properties / ORG\_GRADLE\_PROJECT\_\*

## ファイル・関数の肥大（上位）

| # | パス | 所属箱 | 行数 | 前回比 | 関数数 | 役割 |
|---:|---|---|---:|---:|---:|---|
| 1 | `core-ui/src/main/kotlin/com/mryk814/androidkit/ui/IshouTheme.kt` | :core-ui（意匠テーマ・共通UI部品） | 259 | — | 5 | 紙と墨と印の配色トークン定義（Washi/Aizome/Sumi）と Compose テーマ本体 |
| 2 | `core-network/src/test/kotlin/com/mryk814/androidkit/network/ConnectionCheckerTest.kt` | :core-network（通信・疎通・鍵保護） | 186 | — | 14 | MockWebServer による2段階疎通・CF Access 302転送・タイムアウトの検証 |
| 3 | `buildSrc/src/main/kotlin/ishou/IshouResources.kt` | 意匠リソース生成・整合検査 | 148 | — | 7 | tokens.json から values\*/ishou\_colors.xml を生成・検証する型付き Gradle タスク |
| 4 | `core-ui/src/test/kotlin/com/mryk814/androidkit/ui/IshouTokensSyncTest.kt` | :core-ui（意匠テーマ・共通UI部品） | 146 | — | 9 | tokens.json の写しと IshouTheme.kt の色値・未マップ項目を照合するテスト |
| 5 | `core-ui/src/main/kotlin/com/mryk814/androidkit/ui/ConnectionDiagnosticsSection.kt` | :core-ui（意匠テーマ・共通UI部品） | 145 | — | 1 | 設定画面向けの2段階疎通診断セクションUI |
| 6 | `core-ui/build.gradle.kts` | :core-ui（意匠テーマ・共通UI部品） | 144 | — | 0 | core-ui 定義・kotoba 同期/照合タスク・preBuild の XML 鮮度検査・Maven 公開設定 |
| 7 | `core-ui/src/main/kotlin/com/mryk814/androidkit/ui/StatusBanners.kt` | :core-ui（意匠テーマ・共通UI部品） | 120 | — | 2 | OfflineStatusBanner と UnsentOutboxBanner（実アプリ検証待ち #3） |
| 8 | `core-network/src/main/kotlin/com/mryk814/androidkit/network/ConnectionChecker.kt` | :core-network（通信・疎通・鍵保護） | 111 | — | 4 | /healthz→認証の2段階疎通チェッカー（別ホスト302転送をUnauthorized判定） |
| 9 | `core-sync/src/main/kotlin/com/mryk814/androidkit/sync/OutboxWorkScheduler.kt` | :core-sync（Outbox・冪等性・再送） | 107 | — | 4 | WorkManager による接続待ち・指数バックオフ付き Outbox 再送登録 |
| 10 | `core-sync/src/test/kotlin/com/mryk814/androidkit/sync/OutboxPolicyTableTest.kt` | :core-sync（Outbox・冪等性・再送） | 94 | — | 7 | okuri/status.tsv 全行と MANIFEST SHA-256 を OutboxPolicy.classify と照合 |
| 11 | `core-sync/build.gradle.kts` | :core-sync（Outbox・冪等性・再送） | 91 | — | 0 | core-sync の Android ライブラリ定義・checkOkuriUpstream タスク・Maven 公開設定 |
| 12 | `build-logic/src/main/kotlin/com/mryk814/androidkit/gradle/ReleaseSigning.kt` | リリース署名 Gradle プラグイン | 87 | — | 5 | androidkit.signing.&lt;app&gt;.\* の4プロパティ解決と不足時メッセージ生成 |
| 13 | `build-logic/src/test/kotlin/com/mryk814/androidkit/gradle/ReleaseSigningTest.kt` | リリース署名 Gradle プラグイン | 81 | — | 8 | プロパティ解決・空白トリム・相対パス基準・他アプリ非干渉の単体テスト |
| 14 | `core-sync/src/main/kotlin/com/mryk814/androidkit/sync/OutboxPolicy.kt` | :core-sync（Outbox・冪等性・再送） | 73 | — | 1 | kotoba/okuri/status.tsv に従う送出結果の3分類と appVerdict 優先ルール |
| 15 | `core-ui/src/main/kotlin/com/mryk814/androidkit/ui/RetryableErrorCard.kt` | :core-ui（意匠テーマ・共通UI部品） | 72 | — | 1 | 再試行ボタン付きの共通エラーカード（MaterialTheme 準拠） |

## 読み書き表（データ棚ごと）

| 誰・どの仕事 | 意匠トークン正本（ishou/tokens.json） | 送出分類表正本（okuri/status.tsv） | 意匠トークン写し（core-ui/ishou/tokens.json） | 送出分類表写し（core-sync/okuri） | 生成 Android 色リソース（ishou\_colors.xml） | 公開 AAR・Gradle プラグイン成果物 | 端末 Keystore 鍵・ローカル署名プロパティ |
|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| 利用側 Android アプリ群 | — | — | — | — | 利用・読取 | 利用・読取 | — |
| 手元開発・品質ゲート | 利用・読取 | 利用・読取 | 生成・書込 | 生成・書込 | — | — | 生成・書込 |
| CI・公開・照合ワークフロー | 利用・読取 | 利用・読取 | — | — | 利用・読取 | 生成・書込 | — |
| リリース署名 Gradle プラグイン | — | — | — | — | — | — | 利用・読取 |
| :core-network（通信・疎通・鍵保護） | — | — | — | — | — | — | 生成・利用 |
| :core-sync（Outbox・冪等性・再送） | — | — | — | 利用・読取 | — | — | — |
| :core-ui（意匠テーマ・共通UI部品） | — | — | 利用・読取 | — | — | — | — |
| 意匠リソース生成・整合検査 | — | — | 利用・読取 | — | 生成・書込 | — | — |
| 正本 mryk814/kotoba（外部） | 生成・書込 | 生成・書込 | — | — | — | — | — |

## 読み書き表（置き場ごと）

| 入口 / 仕事 | 正本 mryk814/kotoba（外部） | リポジトリ内の正本写し | 生成 Android 色リソース | GitHub Packages（Maven） | 端末 Keystore・ローカル署名鍵 |
|---|:-:|:-:|:-:|:-:|:-:|
| 利用側 Android アプリ群 | — | — | @color/ishou\_\*を引く | CIで固定版AARを引く | — |
| 手元開発・品質ゲート | gh認証で正本と照合・同期 | 正本の写しを更新する | — | — | — |
| 意匠リソース生成・整合検査 | — | tokens.jsonの写しを読む | 昼夜のishou\_colors.xmlを生成 | — | — |

## 権限と境界

### 正本（kotoba）→ 写し → 生成物の片方向境界

色と送出失敗3分類の正本は private な mryk814/kotoba に置き、android-kit 内の写しと XML は手編集禁止

- core-ui/ishou/tokens.json と core-sync/okuri/status.tsv は同期タスク・kotoba-copy 経由でのみ更新する
- res/values\*/ishou\_colors.xml は buildSrc の GenerateIshouResources が生成し、CheckIshouResources が preBuild 前に鮮度を強制する
- 利用側アプリは色を自前へ手写しせず、:core-ui の IshouTheme または @color/ishou\_\* を直接参照する

### 公開リポジトリと母艦 PC self-hosted runner の境界

fork PR の任意コードを母艦 PC で走らせないため pull\_request トリガーを置かず、手元ゲート＋main/tag 実行に分ける

- ci.yml・publish.yml・kotoba-upstream.yml はいずれも pull\_request トリガーを持たない
- main に入れる前の品質ゲート（configuration-cache 付き unitTest / assembleDebug / lintDebug / build-logic test）は手元で必ず通す
- publish.yml は concurrency.cancel-in-progress: false で直列実行し、テスト・lint 通過後にのみ公開する

### 秘密情報・署名鍵・トークンの隔離境界

API トークン・リリース署名鍵・kotoba 読み取りトークンはコードやログへ出さず、用途別に隔離する

- API トークンは端末内 Android Keystore（AES-GCM 256bit）で暗号化し、ConnectionChecker は別ホストへの 302 転送を追わない（extraHeaders 漏洩防止）
- リリース署名値は ~/.gradle/gradle.properties または ORG\_GRADLE\_PROJECT\_androidkit.signing.\* からのみ読み、不足時も値自体は出力しない
- kotoba-upstream.yml は専用 secret KOTOBA\_READ\_TOKEN（Contents: Read-only）を使い、未設定時は黙って通さず失敗させる

### Configuration Cache・K2 Lint とビルド部品の境界

複合ビルド（includeBuild）と K2 Android Lint を壊さないため、ビルド部品は buildSrc の型付きタスクで書く

- モジュール配下に apply(from = ...) の台本プラグインを置かない（Configuration Cache 非互換および K2 Lint 内部エラーの再発防止）
- 通常の検証と CI は --configuration-cache を有効にし、外部 gh コマンドを呼ぶ正本照合タスクのみ --no-configuration-cache で分離する

