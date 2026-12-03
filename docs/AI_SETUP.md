# AI の設定（Claude・ChatGPT）

このプロジェクトでは、AI に「コードを書く」「ブラウザを操作する（GitHub・Google ドライブ・スプレッドシート・Google Cloud コンソール）」を手伝わせている。
ここには、そのための設定と、守ってほしい使い方をまとめる。**分からなければ、この画面を AI に見せて「この手順どおりに設定を手伝って」と頼んでよい。**

> 製品の画面や名前は変わることがある。うまくいかないときは、各社の公式ヘルプ（下にリンク）を見る。

---

## 1. まず全員がやること（共通・10分）

1. **リポジトリを自分の PC に入れる**（README の「管理画面の開き方」）
2. **AI に渡す「決まりごと」をコピーしておく**（下の「4. AI に最初に貼る文」）
3. **鍵・パスワードを AI に貼らない、Git に入れない**
   - `google_user.json`・`client_secret*.json`・サービスアカウントの鍵は `C:\Users\<名前>\keys\` に置く（プロジェクトの外）
   - ログインのパスワードは AI に入力させず、自分で入れる

---

## 2. Claude で使う（指輪の使い方）

### 2-1. 用意するもの
| もの | 用途 | 入手 |
|---|---|---|
| Claude の有料プラン（Pro / Max / Team） | Chrome 操作は有料プランだけ | https://claude.ai |
| Claude デスクトップアプリ | チャットから PC のフォルダ・Chrome を使う | https://claude.ai/download |
| Google Chrome | AI に操作させるブラウザ | |
| **Claude in Chrome**（拡張機能） | AI が Chrome の画面を読み、クリック・入力する | Chrome ウェブストアで「Claude」 |

### 2-2. Claude in Chrome（ブラウザ操作）の設定
1. Chrome ウェブストアで **Claude in Chrome** を開き「Chrome に追加」
2. Claude のアカウントでログイン
3. パズルのアイコン → 「Claude」の横のピンを押して、ツールバーに出しておく
4. Claude のチャット（claude.ai またはデスクトップアプリ）の **設定 → コネクタ** で「Claude in Chrome」を「設定」→ オンにする
5. 会話ごとに、入力欄の「コネクタ」から **Claude in Chrome をオン** にする（初期状態はオフ）
6. 初めて開くサイトは「このサイトを操作してよいか」を聞かれるので許可する（GitHub・docs.google.com・drive.google.com・console.cloud.google.com・localhost）

公式：https://support.claude.com/ja/articles/12012173 ／ 安全に使う：https://support.claude.com/en/articles/12902428-using-claude-in-chrome-safely

**使い方の例**
- 「localhost:5123 を開いて、給与計算の画面で 2026年11月 を開き、エラーが出ていたら内容を教えて」
- 「この Google スプレッドシートの WBS タブで、No.37 を進行中 50% にして」
- 「GitHub の Actions を開いて、最新の自動テストが緑か見て」

**注意**
- ログイン画面・確認コード・パスワードは **自分で入力** する（AI は止まって待つ）
- 削除・送信・公開など戻せない操作は、AI が実行前に確認してくる。内容を読んでから OK する
- Chrome の操作は時間がかかる・止まることがある。2〜3回止まったら、手でやるか別の方法を頼む

### 2-3. Google ドライブ・スプレッドシートを直接さわらせる（コネクタ）
Claude の **設定 → コネクタ** で「Google Drive」「Google Sheets」「Gmail」をつなぐと、Chrome を使わずに WBS や勤怠シートを読み書きできる（速くて止まりにくい）。
- WBS の更新・勤怠シートのタブ名の修正・Drive のフォルダ作成は、これで行っている

### 2-4. PC のフォルダを使わせる（デスクトップアプリ）
デスクトップアプリのチャットで「＋」→「フォルダを追加」で `C:\Users\<名前>\ProjectSummerWars` を選ぶと、AI がファイルを直接直せる。
- 直したあとは **自分で** `.\save.ps1 "【〇〇担当】何をしたか"`（または git add / commit / push）する

### 2-5. コードを書かせる（Claude Code）
ターミナルで使う場合は Claude Code を入れる（https://code.claude.com）。
- `claude --chrome` で起動すると、Claude in Chrome とつながり、画面で動きを確かめながら直せる
- 担当フォルダの README.md の「AIへの指示プロンプト」を最初に貼る

---

## 3. ChatGPT で使う

ChatGPT にも、ブラウザを操作させる機能（クラウド上のブラウザなど）とコードを書く機能（Codex）がある。機能の名前と場所は時期で変わるので、**公式ヘルプで最新の手順を見る**：https://help.openai.com
- ブラウザ操作：ログインが要る画面では止まり、自分で入力するよう求められる。Google・GitHub のログインは自分で行う
- コード：Codex に GitHub のリポジトリをつなぐ。担当フォルダの README.md のプロンプトを最初に貼る
- Google ドライブ：ChatGPT の「コネクタ（アプリ）」で Google ドライブをつなぐと、ファイルを読める

---

## 4. AI に最初に貼る文（コピーして使う）

```
あなたは「勤怠・給与集計システム」（GitHub: yokota-work793/ProjectSummerWars）の開発を手伝います。
私の担当は【〇〇（例：山川）】で、担当フォルダは【README の分担表のフォルダ】です。
守ること：
- 日本語で答える
- 担当外のファイルは変更しない。変える必要があれば、変えずに「担当者に頼むこと」として書く
- 変更したら、そのフォルダの README.md とテストも直す
- 鍵・パスワード・個人情報をファイルに書かない、Git に入れない
- コミットメッセージは「【〇〇担当】何をしたか」で始める
- 作業したら WBS進捗管理表（Google スプレッドシート）の自分の行を更新する（ステータス・進捗率・備考）
- 戻せない操作（削除・メール送信・push・公開）は、実行前に私に確認する
```

---

## 5. このプロジェクトで AI に頼むときに使う場所

| 何 | どこ |
|---|---|
| コード | GitHub `yokota-work793/ProjectSummerWars`（担当フォルダの README.md にプロンプトあり） |
| 進捗 | Google スプレッドシート「WBS進捗管理表」（WBS・課題・担当者別のタブ） |
| 設計 | Google スプレッドシート「基本設計書」 |
| 動かす | 自分の PC で `.\gradlew bootRun`（5124）と `npm run dev`（5123）。ログインは yamamoto / 1111 |
| Google の鍵 | システム専用アカウントの `kintai_system.json`（docs/GOOGLE_ACCOUNT.md） |
