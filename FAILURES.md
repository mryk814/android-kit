# FAILURES

android-kit で試してうまくいかなかったこと。新しいものを上に足す。

## 2026-12-20 共通 Gradle 設定を buildSrc の Convention Plugin にすると AGP とクラスローダが衝突した

- やろうとしたこと：#19 で 3 モジュールの共通 Android/Gradle 設定を buildSrc の Convention Plugin に集約し、`com.android.tools.build:gradle-api:9.5.3` の型（`LibraryExtension`）を参照しようとした。
- 起きたこと：
  - `implementation("com.android.tools.build:gradle-api:9.5.3")` にすると、`./gradlew.bat --configuration-cache testDebugUnitTest assembleDebug lintDebug` がルートの plugins 解決で `The request for this plugin could not be satisfied because the plugin is already on the classpath with an unknown version` になった（gradle-api の runtime 依存に AGP 本体が入るため）。
  - gradle-api から `com.android.tools.build:gradle` を exclude すると、Kotlin のクラスローダ衝突（`Cannot have abstract method KotlinJvmFactory.createKotlinJvmOptions(): KotlinJvmOptions.`）と AGP 実行時の欠落（`com/google/common/collect/ListMultimap`）が出た。
  - `compileOnly` にするとプラグイン適用時に `com/android/build/api/dsl/LibraryPublishing` の `NoClassDefFoundError` になった。
- 原因：buildSrc のランタイムが親クラスローダになるため、ルートで別に解決する AGP の実行依存と二重になり衝突する。compileOnly では実行時に AGP の型が見えない。
- 直したこと：共通設定はルート `build.gradle.kts` の `subprojects { pluginManager.withPlugin("com.android.library") { ... } }` 1 箇所で当て、モジュールの `build.gradle.kts` から共通ブロックを消した。
- 再発の防ぎ：buildSrc に AGP の型を使う Convention Plugin を置かない（理由をルート `build.gradle.kts` のコメントに残した）。

## 2026-12-19 TestKit の一時プロジェクトを JUnit の TemporaryFolder に置くと AAPT が stableIds.txt を開けず落ちた

- やろうとしたこと：#20 で Gradle TestKit の結合試験を足し、JUnit の `TemporaryFolder`（`%TEMP%\junit...`）の下に最小の Android アプリを作って debug のリソース処理を実行した。
- 起きたこと：`./gradlew -p build-logic test` の試験内で `:app:processDebugResources` が `ERROR: AAPT: ...\junit...\release-signing\app\build\intermediates\stable_resource_ids_file\debug\processDebugResources\stableIds.txt: error: failed to open: データが無効です。 (13).` で失敗した。同じ内容のプロジェクトを pwsh で `%TEMP%` に作って `./gradlew` で直接流すと通る。
- 原因：不明。JUnit の `TemporaryFolder` 配下のときだけ再現した。
- 直したこと：試験プロジェクトを `build-logic/build/testkit-projects` の下に作り、試験後に消すようにした。
- 再発の防ぎ：TestKit の試験のコメントに理由を残した。同じ症状が出たらまずプロジェクトの置き場を確かめる。

## 2026-12-13 色のリソースの確認タスクが、アプリの複合ビルドを BUILD FAILED にし、lint も落とした

- やろうとしたこと：#11（d53f7b4）で、kotoba の tokens.json の写しから色のリソースを作る生成器と確認（`generateIshouResources`・`checkIshouResources`）を、`core-ui/ishou/ishou-resources.gradle.kts` の台本プラグインとして `apply(from = ...)` し、確認を `preBuild` の前に繋いだ。
- 起きたこと：
  - android-kit を includeBuild するアプリ（Nemorium は configuration cache を使う）で、試験が通った後に `Configuration cache problems found in this build.` `Task :android-kit:core-ui:checkIshouResources of type org.gradle.api.DefaultTask: cannot serialize Gradle script object references` で BUILD FAILED（exit 1）。Nemorium の merge:train がどの PR でも落ちた。
  - `:core-ui:lintAnalyzeDebug` が台本を解析して `findFirCompiledSymbol only works on compiled declarations` の lint 内部エラーで落ち、アプリの `:app:lintDebug` まで届かなかった。
- 原因：
  - `doLast` から台本の最上位の関数（`renderIshouResources`）を呼んでいたので、タスクの動作が台本の物（Project を持つ）を掴み、configuration cache に書けない。android-kit の品質ゲートは configuration cache 無しで流していたので見えなかった。
  - Android lint はモジュールの下の Gradle 台本も解析する。最上位に関数と委譲プロパティを持つ台本で、lint の Kotlin 解析（K2 の script 対応）が落ちる。
- 直したこと：生成と確認を `buildSrc` の型のあるタスク（`ishou.GenerateIshouResources`・`ishou.CheckIshouResources`）に移し、入出力をプロパティで受け、実行時に Project や台本に触れないようにした。`core-ui/build.gradle.kts` は登録して値を渡すだけ。台本プラグインは消した（モジュールの下に lint が読む台本が残らない）。
- 再発の防ぎ：
  - ビルドの部品は `apply(from = ...)` の台本でなく `buildSrc` の型で書く（`buildSrc/settings.gradle.kts` の頭に理由を書いた）。
  - 品質ゲートを `--configuration-cache` 付きで流せば同じ種類の問題を拾える。既定にする（`gradle.properties` の `org.gradle.configuration-cache=true`）と publish の資格情報の渡し方も直す必要があるので、ここでは入れていない（PR に提案として書いた）。
