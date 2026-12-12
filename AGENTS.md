# android-kit

個人 Android アプリ群が共通に使う部品（`core-network`・`core-sync`・`core-ui`）と、アプリ側の Gradle プラグイン（`build-logic`）。

GitHub の運用は `~/github-rules.md`。

## 品質ゲート

- 日常も main に入れる前も：`./gradlew testDebugUnitTest assembleDebug` と `./gradlew -p build-logic test`。PR 向けの CI は無いので、main に入れる前に手元で通す。`ci.yml` は main への push と手動実行で母艦 PC の self-hosted runner が同じものを流し、`publish.yml` は `v*` タグの push と手動実行で動く。
- 意匠トークンの写しを変えたら、手元で `./gradlew :core-ui:checkIshouTokensUpstream`（CI は正本の kotoba を読めない。README の「意匠トークン」）。

## 反映

- 使う側へは GitHub Packages で配る。`v*` のタグを push するか、`publish.yml` を手で起動する。
