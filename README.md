# Glass Launcher（仮）v0.1

Pixel 8a / Evolution X（Android 14 以降）を想定した、8 列 × 14 行のサブグリッドに自由配置できるガラス調ホームランチャーです。

- パッケージ: `jp.amulab.glasslauncher`
- minSdk: 34 / targetSdk: 36
- Kotlin + Jetpack Compose + Room
- root / LSPosed / 外部 AppWidgetHost は使いません。

## ダウンロード

- [GitHub Releases v0.1.1](https://github.com/yumedebug/glass-launcher/releases/tag/v0.1.1)
- APK: [GlassLauncher-v0.1.1.apk](https://github.com/yumedebug/glass-launcher/releases/download/v0.1.1/GlassLauncher-v0.1.1.apk)

署名済み release APK は GitHub Actions でビルドしています。v0.1.1 は小サイズへリサイズしたときのウィジェット表示、時計の 1 行 / 2 行切替、フォルダから最後のアプリを取り出す動作、削除判定、編集モード中のフォルダ誤操作を修正しています。

## 特長

- **8 × 14 の自由配置**: セル単位のスナップ、3 ページのホーム。ピクセル座標の固定配置はしていません。
- **編集モード**: アイテムまたは空白の長押しで開始。枠・リサイズハンドル・壁紙の減光・グリッド線を表示。
- **衝突判定**: 重なる配置は赤枠で拒否し、ドロップ時は元の位置へ戻します。自動で押しのけません。
- **リサイズ**: ウィジェットは最小 2 × 2、時計は最小 3 × 3。時計はサイズに応じて 1 行 / 2 行表示を切り替えます。
- **フォルダ**: アプリをアプリの上へドロップして作成。フォルダ内から長押しドラッグでホームへ取り出せます。名前は任意。
- **ドック**: 下部の固定ガラスピル。最大 5 アプリ + 1 フォルダ。ホームと同じく編集・削除できます。
- **内蔵ウィジェット**:
  - 特大時計（分単位更新、2 行表示）
  - 日付（日・曜日・月、日本語）
  - バッテリー残量（%）
  - 天気（Open-Meteo、東京固定座標、直近の成功値をキャッシュ）
  - 音楽（MediaSession のタイトル / アーティスト / アートワーク / 再生・一時停止）
- **ガラス表現**: 半透明の濃色パネル、1dp のハイライト枠、角丸。壁紙は起動時に縮小 + ぼかし画像を生成し、リアルタイムぼかしは行いません。
- **設定**: 角丸、ぼかし量、透過度、アクセント色、編集グリッド表示、モノクロアイコン、既定のホーム設定。
- **アプリドロワー**: 下からスワイプアップ。インストール済みアプリをグリッド表示。
- **永続化**: 配置・サイズ・フォルダ内容・設定を Room / SharedPreferences に保存。再起動後も復元されます。

## ビルド

要件: JDK 17 以上、Android SDK Platform 36 / Build-Tools 36.0.0。

```bash
export JAVA_HOME=/path/to/jdk
export ANDROID_SDK_ROOT=/path/to/android-sdk
echo "sdk.dir=$ANDROID_SDK_ROOT" > local.properties
./gradlew assembleDebug
```

APK は `app/build/outputs/apk/debug/app-debug.apk` に出力されます。

リリース署名を有効にする場合は、以下の環境変数を設定します。

```bash
export KEYSTORE_PATH=/absolute/path/release.jks
export KEYSTORE_PASSWORD=...
export KEY_ALIAS=...
export KEY_PASSWORD=...
./gradlew assembleRelease
```

未設定の場合は debug 署名でビルドされます。

## GitHub Actions

`.github/workflows/build-release.yml` がタグ push（`v*`）または手動実行で APK をビルドします。タグ push 時は GitHub Releases に APK を添付します。

署名用の Repository secrets:

- `KEYSTORE_BASE64`: release keystore の base64
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

secrets が無い場合も debug 署名でビルドと Release は成功します（将来の更新時にアンインストールが必要になる場合があります）。

## 既知の制約

- **MediaSession**: Android の公開 API では、通知リスナーまたは特権権限がないアプリは他アプリのアクティブセッションを取得できません。本アプリは要件どおり `NotificationListenerService` を使わないため、端末やアプリによっては音楽情報が取得できず「セッション情報は利用できません」と表示されます。再生 / 一時停止ボタンはメディアキーでフォールバックします。
- **天気**: 東京（35.681236, 139.767125）固定です。通信失敗時は最後に成功した値を表示します。
- **壁紙**: `WallpaperManager` から取得できない場合は黒 + 金のグラデーションを表示します。
- **検索・追加ジェスチャー・アイコンパック・外部ウィジェット**: 要件外のため実装していません。

## 構成

- `data/`: Room（配置）、設定、アプリ一覧、壁紙ぼかし、天気、MediaSession
- `model/`: グリッド定数・配置モデル
- `ui/`: HomeScreen / PageGrid / DockBar / AppDrawer / FolderOverlay / AddSheet / SettingsScreen
- `ui/components/`: ガラス UI、5 種の内蔵ウィジェット
- `util/`: 衝突判定・スナップ計算、アイコンキャッシュ、アプリ起動
