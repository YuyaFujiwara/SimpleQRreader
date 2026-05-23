# QR Reader

QRコードを読み取って、そのURLをブラウザで開くだけの至極シンプルなAndroidアプリ。

## 機能

- カメラでQRコードをスキャン
- URLが含まれていたらブラウザで自動オープン
- URL以外のテキストはトーストで表示

## 技術スタック

| 項目 | 技術 |
|------|------|
| UI | Jetpack Compose + Material3 |
| カメラ | CameraX |
| QR認識 | ML Kit Barcode Scanning |
| 言語 | Kotlin |
| minSdk | 24 (Android 7.0) |

## プロジェクト構成

```
app/src/main/java/com/example/qrreader/
├── MainActivity.kt        # カメラ権限の管理・画面表示
├── QrScannerScreen.kt     # CameraX + ML Kit でQR読み取り
└── theme/                  # Material3 テーマ定義
    ├── Color.kt
    ├── Theme.kt
    └── Type.kt
```

## ビルド・インストール

### 方法1: build.bat（推奨）

```bat
build.bat
```

ビルド後、同一LAN上のスマホからAPKをダウンロードできるHTTPサーバーが起動します。
表示されたURLにスマホのブラウザからアクセスしてインストールしてください。

### 方法2: Android Studio

プロジェクトをAndroid Studioで開いて ▶ Run。

### 方法3: コマンドライン

```bat
set JAVA_HOME=C:\Program Files\Android\Android Studio\jbr
gradlew.bat assembleDebug
```

APKは `app/build/outputs/apk/debug/app-debug.apk` に生成されます。

## 権限

- `CAMERA` — QRコード読み取りのため
