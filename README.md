# やりたいこと100 ウィジェット

ホーム画面に「今日の1枚」を表示するAndroidウィジェット。データはGoogleスプレッドシート（GAS）と同期。

## 最初に1回だけ：Secrets を登録
リポジトリの Settings → Secrets and variables → Actions → New repository secret
- `API_URL`：GASのウェブアプリURL（…/exec で終わる）
- `API_KEY`：Code.gs に書いた合言葉

登録したら Actions → Build APK → Run workflow で再ビルド。

## インストール
1. スマホでこのリポジトリの Releases →「最新版」を開く
2. `Yaritai100.apk` をダウンロードしてインストール（「提供元不明のアプリ」を許可）
3. ホーム画面を長押し → ウィジェット →「やりたいこと100」を置く

## 使い方
- タイトルをタップ → やりたいこと100の画面を開く
- 「★ 今日の1枚…」の行をタップ → 今すぐ同期（普段は30分ごと）
- 「もう1枚 ↻」→ 別の項目へ（翌日リセット）
- 「達成！」→ 2回タップで確定。スプレッドシートにも記録
