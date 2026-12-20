<!-- 生成物。手で直さない。正本は docs/app-map/map.yaml、作り直しは env-map app render -->
# android-kit アプリ内の地図 — 標準設計図（Mermaid）

> わかりやすく整理した図（[app-map.html](app-map.html) / [APP_MAP.md](APP_MAP.md)）とは別に、一般的なシステム設計書で使う標準図（構成図・データフロー図・ER図・シーケンス図）を同じ正本 `map.yaml` から自動生成しています。

## 1. システム構成図（Architecture Diagram）

赤破線が迂回（`bypass`）、黄破線が途切れ（`missing`）です。枯れ（`dead`）ノードは除外しています。

```mermaid
flowchart LR
  subgraph 1_Entry["クライアント／プレゼンテーション層 (entry)"]
    n_consumer_apps["利用側 Android アプリ群"]
    n_dev_cli["手元開発・品質ゲート"]
  end
  subgraph 2_Boundary["インターフェース層（API・プロトコル境界） (boundary)"]
    n_ci_gate["CI・公開・照合ワークフロー"]
    n_build_logic["リリース署名 Gradle プラグイン"]
  end
  subgraph 3_domain["ドメイン層 (domain)"]
    n_core_network[":core-network（通信・疎通・鍵保護）"]
    n_core_sync[":core-sync（Outbox・冪等性・再送）"]
    n_core_ui[":core-ui（意匠テーマ・共通UI部品）"]
  end
  subgraph 4_Worker["非同期ワーカー (worker)"]
    n_ishou_codegen["意匠リソース生成・整合検査"]
  end
  subgraph 5_Store["データ層 (store)"]
    n_local_copies[("リポジトリ内の正本写し")]
    n_generated_res[("生成 Android 色リソース")]
  end
  subgraph 6_Ext["外部依存（ext） (ext)"]
    n_kotoba_upstream{{"正本 mryk814/kotoba（外部）"}}
    n_github_packages{{"GitHub Packages（Maven）"}}
    n_android_keystore{{"端末 Keystore・ローカル署名鍵"}}
  end
  n_consumer_apps -->|"通信・疎通部品を呼ぶ"| n_core_network
  n_consumer_apps -->|"Outbox・UUIDv7を使う"| n_core_sync
  n_consumer_apps -->|"テーマ・診断UIを使う"| n_core_ui
  n_consumer_apps -->|"@color/ishou_*を引く"| n_generated_res
  n_consumer_apps -->|"CIで固定版AARを引く"| n_github_packages
  n_consumer_apps -.->|"[途切れ] 署名プラグイン未移行(5アプリ)"| n_build_logic
  n_dev_cli -->|"same-repo PR・main push・v*タグ…"| n_ci_gate
  n_dev_cli -->|"gh認証で正本と照合・同期"| n_kotoba_upstream
  n_dev_cli -->|"正本の写しを更新する"| n_local_copies
  n_ci_gate -->|"毎朝6:17に正本差分を照合"| n_kotoba_upstream
  n_ci_gate -->|"preBuild前にXML整合を検査"| n_ishou_codegen
  n_ci_gate -->|"AARとプラグインを公開・検証"| n_github_packages
  n_ishou_codegen -->|"tokens.jsonの写しを読む"| n_local_copies
  n_ishou_codegen -->|"昼夜のishou_colors.xmlを生成"| n_generated_res
  n_core_ui -->|"tokens.jsonとKotlin値を照合"| n_local_copies
  n_core_sync -->|"okuri/status.tsv全行を照合"| n_local_copies
  n_core_network -->|"APIトークンを暗号化・復号"| n_android_keystore
  n_build_logic -->|"ローカル署名プロパティを読む"| n_android_keystore
  linkStyle 5 stroke:#c47f00,stroke-width:2px,stroke-dasharray:5 4
```

## 2. データライフサイクル・DFD（Data Flow & Lineage）

各データ棚が **どこから生まれ（Origin）→ どこに貯まり → どこで消費されるか（Consumers）** と、親データからの派生関係（破線）を示します。

```mermaid
flowchart LR
  subgraph Sources["発生源・生成元 (Origin)"]
    o_n_kotoba_upstream["正本 mryk814/kotoba（外部）"]
    o_n_dev_cli["手元開発・品質ゲート"]
    o_n_ishou_codegen["意匠リソース生成・整合検査"]
    o_n_ci_gate["CI・公開・照合ワークフロー"]
    o_n_core_network[":core-network（通信・疎通・鍵保護）"]
  end
  subgraph Shelves["データ棚・DB (Data Stores)"]
    s_shelf_kotoba_tokens[("意匠トークン正本（ishou/tokens.json）<br/>(一次資産)")]
    s_shelf_kotoba_okuri[("送出分類表正本（okuri/status.tsv）<br/>(一次資産)")]
    s_shelf_local_tokens[("意匠トークン写し（core-ui/ishou/tokens…<br/>(再構築可)")]
    s_shelf_local_okuri[("送出分類表写し（core-sync/okuri）<br/>(再構築可)")]
    s_shelf_ishou_xml[("生成 Android 色リソース（ishou_colors…<br/>(再構築可)")]
    s_shelf_maven_artifacts[("公開 AAR・Gradle プラグイン成果物<br/>(再構築可)")]
    s_shelf_keystore_secrets[("端末 Keystore 鍵・ローカル署名プロパティ<br/>(正本状態)")]
  end
  subgraph Consumers["利用先・消費先 (Consumers)"]
    u_n_dev_cli["手元開発・品質ゲート"]
    u_n_ci_gate["CI・公開・照合ワークフロー"]
    u_n_ishou_codegen["意匠リソース生成・整合検査"]
    u_n_core_ui[":core-ui（意匠テーマ・共通UI部品）"]
    u_n_core_sync[":core-sync（Outbox・冪等性・再送）"]
    u_n_consumer_apps["利用側 Android アプリ群"]
    u_n_core_network[":core-network（通信・疎通・鍵保護）"]
    u_n_build_logic["リリース署名 Gradle プラグイン"]
  end
  o_n_kotoba_upstream -->|"kotoba の tokens.css から …"| s_shelf_kotoba_tokens
  s_shelf_kotoba_tokens -->|"syncKotoba / checkKotob…"| u_n_dev_cli
  s_shelf_kotoba_tokens -->|"kotoba-upstream.yml が毎朝…"| u_n_ci_gate
  o_n_kotoba_upstream -->|"全アプリ共通の送出失敗3分類規約として管理"| s_shelf_kotoba_okuri
  s_shelf_kotoba_okuri -->|"syncKotoba（syncOkuri）で …"| u_n_dev_cli
  s_shelf_kotoba_okuri -->|"kotoba-upstream.yml が毎朝…"| u_n_ci_gate
  o_n_dev_cli -->|"./gradlew --no-configur…"| s_shelf_local_tokens
  s_shelf_kotoba_tokens -.->|"派生"| s_shelf_local_tokens
  s_shelf_local_tokens -->|"GenerateIshouResources …"| u_n_ishou_codegen
  s_shelf_local_tokens -->|"IshouTokensSyncTest が I…"| u_n_core_ui
  o_n_dev_cli -->|"./gradlew --no-configur…"| s_shelf_local_okuri
  s_shelf_kotoba_okuri -.->|"派生"| s_shelf_local_okuri
  s_shelf_local_okuri -->|"OutboxPolicyTableTest が…"| u_n_core_sync
  o_n_ishou_codegen -->|"./gradlew :core-ui:gene…"| s_shelf_ishou_xml
  s_shelf_local_tokens -.->|"派生"| s_shelf_ishou_xml
  s_shelf_ishou_xml -->|"XML テーマ・通知・時計・ウィジェットから …"| u_n_consumer_apps
  s_shelf_ishou_xml -->|"checkIshouResources が p…"| u_n_ci_gate
  o_n_ci_gate -->|"publish.yml がテスト・lint 通…"| s_shelf_maven_artifacts
  s_shelf_ishou_xml -.->|"派生"| s_shelf_maven_artifacts
  s_shelf_local_okuri -.->|"派生"| s_shelf_maven_artifacts
  s_shelf_maven_artifacts -->|"各アプリの CI が androidKitVe…"| u_n_consumer_apps
  o_n_core_network -->|"TokenCipher がアプリ初回利用時に …"| s_shelf_keystore_secrets
  o_n_dev_cli -->|"本人がローカル gradle.properti…"| s_shelf_keystore_secrets
  s_shelf_keystore_secrets -->|"API トークンの暗号化・復号に使用"| u_n_core_network
  s_shelf_keystore_secrets -->|"ReleaseSigningPlugin が …"| u_n_build_logic
```

## 3. データモデル・派生関係（ER Diagram）

正本・一次資産・再構築可能データ・一時キャッシュの棚と主要テーブル、親子派生関係を示します。

```mermaid
erDiagram
  S_SHELF_KOTOBA_TOKENS {
    string shelf_kind "一次資産"
    string store_node "正本 mryk814/kotoba（外部）"
    table ishou_tokens_json "ishou/tokens.json"
  }
  S_SHELF_KOTOBA_OKURI {
    string shelf_kind "一次資産"
    string store_node "正本 mryk814/kotoba（外部）"
    table okuri_status_tsv "okuri/status.tsv"
  }
  S_SHELF_LOCAL_TOKENS {
    string shelf_kind "再構築可"
    string store_node "リポジトリ内の正本写し"
    table core_ui_ishou_tokens_json "core-ui/ishou/tokens.json"
    table core_ui_ishou_upstream_properties "core-ui/ishou/upstream.properti…"
  }
  S_SHELF_LOCAL_OKURI {
    string shelf_kind "再構築可"
    string store_node "リポジトリ内の正本写し"
    table core_sync_okuri_status_tsv "core-sync/okuri/status.tsv"
    table core_sync_okuri_MANIFEST "core-sync/okuri/MANIFEST"
  }
  S_SHELF_ISHOU_XML {
    string shelf_kind "再構築可"
    string store_node "生成 Android 色リソース"
    table values_ishou_colors_xml "values/ishou_colors.xml"
    table values_night_ishou_colors_xml "values-night/ishou_colors.xml"
  }
  S_SHELF_MAVEN_ARTIFACTS {
    string shelf_kind "再構築可"
    string store_node "GitHub Packages（Maven）"
    table core_network_AAR "core-network AAR"
    table core_sync_AAR "core-sync AAR"
    table core_ui_AAR "core-ui AAR"
    table release_signing_plugin_POM "release-signing plugin POM"
  }
  S_SHELF_KEYSTORE_SECRETS {
    string shelf_kind "正本状態"
    string store_node "端末 Keystore・ローカル署名鍵"
    table AndroidKeyStore "AndroidKeyStore"
    table gradle_properties___ORG_GRADLE_PROJECT__ "gradle.properties / ORG_GRADLE_…"
  }
  S_SHELF_KOTOBA_TOKENS ||--o{ S_SHELF_LOCAL_TOKENS : derived_from
  S_SHELF_KOTOBA_OKURI ||--o{ S_SHELF_LOCAL_OKURI : derived_from
  S_SHELF_LOCAL_TOKENS ||--o{ S_SHELF_ISHOU_XML : derived_from
  S_SHELF_ISHOU_XML ||--o{ S_SHELF_MAVEN_ARTIFACTS : derived_from
  S_SHELF_LOCAL_OKURI ||--o{ S_SHELF_MAVEN_ARTIFACTS : derived_from
```

## 4. 主要処理シーケンス図（Sequence Diagrams）

### v\* タグで共通ライブラリを公開しアプリ CI へ届ける（健全）

手元品質ゲート → v\* タグ push → self-hosted runner でテスト・lint・公開・POM 到達検証 → 利用側アプリ CI 取得

```mermaid
sequenceDiagram
  participant n_dev_cli as 手元開発・品質ゲート
  participant n_ci_gate as CI・公開・照合ワークフロー
  participant n_ishou_codegen as 意匠リソース生成・整合検査
  participant n_github_packages as GitHub Packages（Maven）
  participant n_consumer_apps as 利用側 Android アプリ群
  n_dev_cli->>n_ci_gate: 手元品質ゲートを通し v* タグを push
  n_ci_gate->>n_ishou_codegen: publish.yml がテスト・lint を再実行
  n_ishou_codegen->>n_github_packages: preBuild 前に色 XML の鮮度を検査
  n_github_packages->>n_consumer_apps: AAR 3種と署名プラグインを公開・POM 検証
```

### kotoba の意匠・送出規約の変更を取り込む（健全）

毎朝照合で差分検知 → 手元同期 → XML 再生成 → 単体テストで Kotlin 側を追随

```mermaid
sequenceDiagram
  participant n_kotoba_upstream as 正本 mryk814/kotoba（外部）
  participant n_local_copies as リポジトリ内の正本写し
  participant n_ishou_codegen as 意匠リソース生成・整合検査
  participant n_generated_res as 生成 Android 色リソース
  participant n_core_ui as :core-ui（意匠テーマ・共通UI部品）
  n_kotoba_upstream->>n_local_copies: 正本（kotoba main）の更新を検知
  n_local_copies->>n_ishou_codegen: tokens.json / okuri の写しを更新
  n_ishou_codegen->>n_generated_res: Android 色リソース XML を再生成
  n_generated_res->>n_core_ui: 更新された XML を Git に反映
```

### オフライン書き込みを Outbox 再送し疎通・失敗を診断する（迂回あり）

UUIDv7 冪等キー付き再送 → 2段階疎通・3分類判定 → バナーと診断セクションで復旧

```mermaid
sequenceDiagram
  participant n_consumer_apps as 利用側 Android アプリ群
  participant n_core_sync as :core-sync（Outbox・冪等性・再送）
  participant n_core_network as :core-network（通信・疎通・鍵保護）
  participant n_core_ui as :core-ui（意匠テーマ・共通UI部品）
  n_consumer_apps->>n_core_sync: 端末 Outbox へ書き込みを積む
  n_core_sync->>n_core_network: WorkManager で再送し結果を 3 分類
  Note over n_core_network: [注意] 本物の Cloudflare Access での実戦検証が awai#231 待ちで保…
  n_core_network->>n_core_ui: 2段階疎通チェックと暗号化トークンで通信
  Note over n_core_ui: [注意] UnsentOutboxBanner の実アプリ画面での見た目・件数表示確認が未完了（…
```

### 全アプリのリリース署名を 1 方式へ移行する（途切れあり）

各アプリ独自の鍵読み口を廃し、com.mryk814.androidkit.release-signing へ統一する移行経路

```mermaid
sequenceDiagram
  participant n_consumer_apps as 利用側 Android アプリ群
  participant n_build_logic as リリース署名 Gradle プラグイン
  participant n_android_keystore as 端末 Keystore・ローカル署名鍵
  Note over n_consumer_apps: [途切れ] kokokana 以外の5アプリ（teqtek / irodori / yamabik…
  n_consumer_apps-->>n_build_logic: 利用側アプリへ署名プラグインを適用
  n_build_logic->>n_android_keystore: 署名設定を解決し欠損時は release のみ停止
```

