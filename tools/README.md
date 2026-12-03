# tools（担当：指輪）

## google-login.ps1：本人の Google アカウントで使う鍵を作る

サービスアカウントは保存容量を持たないため、個人の Gmail のマイドライブに PDF や勤怠表を作れません。
個人の Gmail で使うときは、このスクリプトで「authorized_user」形式の鍵を作り、`GOOGLE_CREDENTIALS` に指定します（gcloud は要りません）。

1. Google Cloud コンソール →「API とサービス」で Google Drive API と Google Sheets API を有効にする
2. 「OAuth 同意画面」を作り（外部・テスト）、テストユーザーに自分の Gmail を足す
3. 「認証情報」→ OAuth クライアント ID（デスクトップ アプリ）→ JSON を `C:\Users\<名前>\keys\client_secret.json` に保存
4. `powershell -ExecutionPolicy Bypass -File tools\google-login.ps1` → ブラウザでログインして許可
5. `C:\Users\<名前>\keys\google_user.json` ができる。`$env:GOOGLE_CREDENTIALS="$env:USERPROFILE\keys\google_user.json"` にして起動

- 鍵（client_secret.json・google_user.json）は絶対に Git に入れない。プロジェクトの外（keys フォルダ）に置く

## 2026/12/3 からの使い方（システム専用アカウント方式）
- 鍵を作るのは**指輪だけ**。システム専用の Gmail でログインし、`-Out "$env:USERPROFILE\keys\kintai_system.json"` を付けて実行する
- メンバーは作らない。指輪から `kintai_system.json` をもらって使う。手順は docs/GOOGLE_ACCOUNT.md
