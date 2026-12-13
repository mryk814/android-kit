# FAILURES

android-kit で試してうまくいかなかったこと。新しいものを上に足す。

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
