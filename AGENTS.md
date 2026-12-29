# android-kit

個人 Android アプリ群が共通に使う部品（`core-network`・`core-sync`・`core-ui`）と、アプリ側の Gradle プラグイン（`build-logic`）。

GitHub の運用は `~/github-rules.md`。

## 品質ゲート

- 日常も main に入れる前も：`./gradlew --configuration-cache testDebugUnitTest assembleDebug lintDebug` と `./gradlew --configuration-cache -p build-logic test`（configuration cache を付けるのは、アプリの複合ビルドでだけ落ちる壊れを手元で見つけるため。FAILURES.md の 2026-12-13）。`ci.yml` は main への push と同一リポジトリの PR（Dependabot を含む）で `assembleDebug` だけを実行し、手動実行時に単体試験・lint・build-logic 試験を加える。fork PR は母艦のジョブをスキップし、理由を PR にコメントする。下書き PR は ready_for_review まで走らせない。`publish.yml` は `v*` タグの push と手動実行で動く。
- kotoba の正本（tokens.json・okuri/status.tsv）を写し直す・照合するときは手元で `./gradlew --no-configuration-cache :syncKotoba` と `./gradlew --no-configuration-cache :checkKotobaUpstream`（CI は正本の kotoba を読めない。README の「kotoba の正本（tokens.json・okuri/status.tsv）を写し直す」）。

## 反映

- 使う側へは GitHub Packages で配る。`v*` のタグを push するか、`publish.yml` を手で起動する。
