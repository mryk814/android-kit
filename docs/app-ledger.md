# アプリ別 android-kit 版台帳

最終確認: 2026-12-20（各アプリの既定ブランチの `build.gradle.kts` を `gh api` で取得して確認）

各アプリの既定ブランチが指す `androidKitVersion` の現行値。手元の複合ビルド（隣の `android-kit` clone を `includeBuild`）では版に関わらず手元のソースが使われるので、この版が効くのは主に GitHub Packages から引く CI。

| アプリ | 既定ブランチ | androidKitVersion | 使う部品 | リリース署名プラグイン | 版を上げた PR・備考 |
|---|---|---|---|---|---|
| teqtek | main | 0.2.1 | core-network・core-sync・core-ui | 未適用 | mryk814/teqtek#438（2026-12-19 マージ済み） |
| irodori | main | 0.2.1 | core-network・core-sync | 未適用 | mryk814/irodori#624（2026-12-19 マージ済み） |
| yamabiko | main | 0.2.1 | core-ui・core-sync | 未適用 | mryk814/yamabiko#95（2026-12-19 マージ済み） |
| nemorium | main | 0.2.1 | core-network・core-sync・core-ui | 未適用 | — |
| kokokana | main | 0.2.1 | core-network・core-sync・core-ui | 適用済み（0.2.1） | — |
| awai（phone・watch） | master | 0.2.1 | core-network | 未適用 | mryk814/awai#293 完了 |
| tasuken | — | 対象外（2026-12-19 アーカイブ） | — | — | 個人開発対象外 |

- 利用中の 6 アプリ（teqtek・irodori・yamabiko・nemorium・kokokana・awai）はすべて公開済みの `0.2.1` を指す。
- リリース署名の Gradle プラグイン（`com.mryk814.androidkit.release-signing`）は kokokana が適用済み。ほかの利用側アプリは未適用。
- 横断の残件は `mryk814/android-kit#3`（mryk814/awai#231 の本人作業待ち）。
