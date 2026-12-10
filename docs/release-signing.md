# リリース署名の決まりと移行手順

全アプリのリリース署名を、Gradle プラグイン `com.mryk814.androidkit.release-signing` を使う 1 つの方式に揃える。
プラグインは値を Gradle プロパティ `androidkit.signing.<app>.<項目>` からだけ読む。

| 項目 | プロパティ名 |
|---|---|
| 鍵ファイル | `androidkit.signing.<app>.storeFile`（絶対パス、`~/` 始まり、またはルートプロジェクトからの相対パス） |
| 鍵ファイルのパスワード | `androidkit.signing.<app>.storePassword` |
| 鍵の名前 | `androidkit.signing.<app>.keyAlias` |
| 鍵のパスワード | `androidkit.signing.<app>.keyPassword`（鍵ファイルと同じでも省略しない） |

値の置き場所は次の 3 つから選ぶ。どれも Gradle 自身の仕組みで、プラグインからは同じに見える。

- 手元の PC：`~/.gradle/gradle.properties` に書く。リポジトリの外なので Git に入らない。
- 一回だけ：`./gradlew assembleRelease -Pandroidkit.signing.awai.storeFile=...`
- CI・スクリプト：環境変数 `ORG_GRADLE_PROJECT_androidkit.signing.<app>.<項目>`。名前に `.` を含むので、bash では `export` ではなく `env "ORG_GRADLE_PROJECT_androidkit.signing.awai.storePassword=..." ./gradlew ...` の形で渡す。

値が足りない時、debug・テスト・lint は通り、release の APK / AAB を作るタスク（`package*Release`、`sign*ReleaseBundle`）だけが、足りないプロパティ名を挙げて止まる。値そのものはメッセージに出ない。

## アプリ側の書き方

`settings.gradle.kts`（隣に android-kit を clone している時）:

```kotlin
pluginManagement {
    includeBuild("../android-kit/build-logic")
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
```

GitHub Packages から読む時は、`pluginManagement.repositories` に README の「GitHub Packages から参照する」と同じ `maven { ... }` を足し、版を付けて `id("com.mryk814.androidkit.release-signing") version "0.1.0"` と書く。

`app/build.gradle.kts`:

```kotlin
plugins {
    id("com.android.application")
    id("com.mryk814.androidkit.release-signing")
}

androidKitSigning {
    app = "awai"                 // プロパティ名の <app>。英小文字・数字・ハイフン
    // requireOnRelease = false  // 未署名の release を作ってよいアプリだけ
}
```

今ある `signingConfigs { create("release") { ... } }` と、`buildTypes.release.signingConfig = ...` は消す。プラグインが `release` 署名設定を作って release ビルド型に当てる。

## 移行手順（アプリごと）

移行で変わるのは値の渡し方だけで、鍵ファイルは今のものを使い続ける。**別の鍵で署名した APK は上書きインストールできず、入れ直すと端末のデータが消える。** 最後の手順の照合を飛ばさない。

1. 今の渡し方を下の表で確かめ、同じ値を新しいプロパティ名で `~/.gradle/gradle.properties` に書く（またはリリース用スクリプトの環境変数を付け替える）。値の前後の空白は読む時に落とす（gradle.properties の行末の空白で失敗しないように）。
   - `storeFile` が相対パスなら、絶対パスか `~/` 始まりに直す。プラグインは相対パスをルートプロジェクトから読むが、今のアプリの多くは app モジュールから読んでいる（`file(...)`）。
2. release 署名する application モジュールすべてに、上の書き方で同じ `app` 名を当てる。時計のモジュールを持つアプリは、スマホと同じ鍵でないと Data Layer がつながらないので、片方だけ移さない。古い読み口（環境変数名・`keystore.properties`・`-P<app>Keystore` など）を消し、リリース手順の文書とスクリプトも新しい名前に直す。
3. 値を渡さずに `./gradlew assembleRelease` を流し、足りないプロパティ名を挙げて止まることを確かめる。
4. 値を渡して `./gradlew assembleRelease` を流し、証明書を照合する：

   ```bash
   apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
   ```

   出てきた `certificate SHA-256 digest` が、移行前の release APK（または端末に入っているもの）と同じであることを確かめてから入れる。時計の APK も同じように照合する。

| アプリ | 今の渡し方 | 新しい値の出どころ |
|---|---|---|
| nemorium（`android/app`） | 環境変数 `BOOK_MANAGER_ANDROID_KEYSTORE` / `_STORE_PASSWORD` / `_KEY_ALIAS` / `_KEY_PASSWORD`。足りないと黙って未署名 | 同じ 4 つの値を `androidkit.signing.nemorium.*` へ。未署名で止まるようになる |
| awai（`phone/app`） | `-PawaiKeystore`（パス）・`-PawaiKeyAlias`（無ければ `awai-phone`）・環境変数 `AWAI_KEYSTORE_PASSWORD` / `AWAI_KEY_PASSWORD`（無ければ前者） | `androidkit.signing.awai.*`。鍵の名前と鍵のパスワードも省略せず書く |
| tasken（`android-app/app`） | `android-app/keystore.properties` → Gradle プロパティ / 環境変数 `TASKEN_ANDROID_KEYSTORE` 系の順 | `keystore.properties` の 4 つの値を `androidkit.signing.tasken.*` へ。`storeFile` は今もルートプロジェクト（`android-app/`）から読んでいるので、相対パスのままでも同じファイルを指す |
| yamabiko（`android/app` と `android/watch`。両方を移す） | `~/.yamabiko-signing/release.jks` と同じ場所の `password.txt` を固定で読む。鍵の名前は `yamabiko`、鍵のパスワードは鍵ファイルと同じ | `storeFile=~/.yamabiko-signing/release.jks`、`password.txt` の中身を `storePassword` と `keyPassword` の両方へ、`keyAlias=yamabiko` |

teqtek は release 署名の設定を持っていない（debug 鍵だけ）。release を作る時に同じ形で足す。
