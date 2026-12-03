# 勤怠・給与集計システム

## まずここを読む（AI での画面操作と GitHub への保存）

### A. Claude に画面を操作させる
**必要なのは「Claude in Chrome」という Chrome の拡張機能**（Claude の設定画面の「プラグイン」ではない）。Claude の有料プラン（Pro / Max / Team）が要る。
1. Chrome で Chrome ウェブストアを開き「**Claude**」（提供元 Anthropic）を検索 →「Chrome に追加」
2. 拡張機能で Claude のアカウントにログイン → パズルのアイコン →「Claude」の横のピンを押す
3. Claude（claude.ai かデスクトップアプリ）の **設定 → コネクタ** で「Claude in Chrome」をオン
4. チャットの入力欄の「＋」（コネクタ）で **Claude in Chrome をオン**（会話ごとに毎回）
5. 頼む：「localhost:5123 を開いて、給与計算で 2026年11月 を開き、エラーがあれば教えて」
- 初めてのサイトは「操作してよいか」を聞かれるので許可する
- **ログイン・パスワードは自分で入れる**。削除や送信の前は AI が確認してくるので、読んでから OK
- あると便利：設定 → コネクタ の **Google Drive / Google Sheets**（WBS や勤怠シートを Chrome なしで直接読み書きできる）。デスクトップアプリで「＋ → フォルダを追加」で `ProjectSummerWars` を選ぶと、ファイルも直接直せる

### B. ChatGPT に画面を操作させる
- ChatGPT の画面で、ブラウザを使う機能（クラウド上のブラウザでサイトを操作する）を選んで頼む。機能の名前と場所はよく変わるので、**https://help.openai.com で「cloud browser」を検索して最新の手順を見る**
- ログインが要る画面では止まるので、「ブラウザを引き継ぐ」で自分でログインしてから戻す
- コードは **Codex** に GitHub のリポジトリをつないで頼む。Google ドライブは「アプリ（コネクタ）」でつなぐ

### C. 変更を GitHub に送る（push）
PowerShell で、プロジェクトのフォルダに入ってから：
```
cd ~\ProjectSummerWars
.\save.ps1 "【〇〇担当】何をしたか"
```
- `save.ps1` が「保存（commit）→ ほかの人の変更を取り込む（pull）→ 送る（push）」を全部やる。緑の「GitHub に送りました」が出れば完了
- 手でやるときは `git add -A` → `git commit -m "【〇〇担当】何をしたか"` → `git pull --rebase` → `git push`
- 送ったら GitHub の「Actions」で自動テストが**緑**か見る（赤なら直す）。AI に「GitHub の Actions を開いて最新が緑か見て」と頼んでもよい
- **鍵ファイル・パスワードは入れない**。担当外のファイルは変えない

### D. 本物の Google につなぐ（システム専用アカウントの鍵）
- システムは**専用の Gmail 1つ**の鍵 `kintai_system.json` で Google につなぐ。指輪から個別にもらい、`C:\Users\自分\keys\` に置く（Git には入れない）
- 起動：`$env:GOOGLE_CREDENTIALS="$env:USERPROFILE\keys\kintai_system.json"` → `.\gradlew bootRun`。鍵なしで起動すると仮データで動く（画面と計算の確認はこれで十分）
- 作り方・配り方・困ったときは **[docs/GOOGLE_ACCOUNT.md](docs/GOOGLE_ACCOUNT.md)**。サービスアカウントは使わない

AI に最初に貼る決まりごとや、もっと詳しい設定は **[docs/AI_SETUP.md](docs/AI_SETUP.md)**。

---

社員管理・月次集計・交通費/経費フォームの取り込み・社労士へのCSV送付を行う社内システム。
**画面は React（`frontend/`）、データと計算は Java（Spring Boot の API・`src/`）。** 画面は API（`/api/...`）を呼ぶだけで、計算や判断は Java に書く。
給与計算そのものは社労士が行う。このシステムは、社労士に渡すデータ（1人×1か月）を正しく集めてまとめる。
**Java 版はまだ構築中。** GAS 版は 2026-11-26 に停止済み（トリガー削除・デプロイのアーカイブ・メニュー非表示。社員管理表は「旧_社員管理表」として残してある）。

## 分担（だれが・何を）
| 人 | 担当 | 担当フォルダ・ファイル | まずやること |
|---|---|---|---|
| 指輪 | 画面・設定・全体のまとめ | `frontend/`（React の画面すべて）、`src/main/java/app/kintai/settings/`、`config/HomeController.java`、`src/test/java/app/kintai/ScreensTest.java` | 全体の調整及びシステムの土台を作成 |
| 横田 | 勤怠シートの読み取り・**集計ルール** | `src/main/java/app/kintai/attendance/`、`aggregate/`、それぞれのテスト | 社労士に集計ルールを確認し、テスト→AggregationRules の順で直す |
| 山川 | 月次集計・交通費経費・ログイン・DB | `src/main/java/app/kintai/monthly/`、`expense/`、`config/SecurityConfig.java`、`account/`（ログインする人と役割）、`src/main/resources/db/migration/`、それぞれのテスト | 社労士が読める CSV の形を確認し、MonthlyColumns を合わせる |
| 宮谷 | 社員管理・Google 連携 | `src/main/java/app/kintai/employee/`、`google/`、そのテスト | サービスアカウントを作り、本物の Google で登録〜共有を確かめる |
| 全員 | 共通部分 | `common/`、`KintaiApplication.java`、`application.yml`、`build.gradle` など | 変えるときはチームに相談 |

**自分の担当外のファイルは変更しない。** 変えてほしいときは担当者に伝える（Issue か Pull Request に名前を書く）。
各フォルダの README.md に「担当内容」と「AIへの指示プロンプト（担当外を変更しない指示入り）」がある。AI に頼むときはそれをコピーして使う。

## いま各メンバーにやってほしいこと（2026/12/1 時点・指輪より）

指輪の手が空かないので、各自で進めてください。詳しい行は **WBS進捗管理表の No.**、AI の設定は **[docs/AI_SETUP.md](docs/AI_SETUP.md)**。
終わったら WBS の自分の行（ステータス・進捗率・備考）を更新し、`.\save.ps1 "【〇〇担当】何をしたか"` で GitHub に入れる。

### 山川（月次集計・交通費経費・ログイン・DB）
| 順 | やること | WBS | 終わりの目安 |
|---|---|---|---|
| 1 | 交通費・経費フォームの**持ち主に回答シートを作って共有してもらう**（フォーム編集画面 →「回答」→「スプレッドシートにリンク」→ sashiwa0713naoto@gmail.com に共有） | 39 | 回答シートの URL が手元にある |
| 2 | 画面「設定」の「交通費フォームの回答シート」「経費フォームの回答シート」に URL を入れて保存する。給与計算で「勤怠を取り込み直す」→「取込」欄が「反映済」になるか | 40 | 1人分でも金額が入る |
| 3 | 承認・振込の状態を**サーバーに保存**する（今はブラウザに保存。`monthly/` に表を作り Flyway は V9 から） | 5 | 別の PC で開いても同じ段階になる |
| 4 | 3 とメールをつなぐ（`payroll/PayrollNotifier` はできている。段階が変わったら呼ぶ） | 31 | 社労士へ回すとメールが届く |
| 5 | 社員マイページ用に「社員」の役割を足す（1月から） | 72 | |

### 横田（勤怠の読み取り・集計ルール）
| 順 | やること | WBS | 終わりの目安 |
|---|---|---|---|
| 1 | 社労士に**残業・深夜の端数**の扱いを確認する（回答を課題タブへ） | 35 | 回答が課題タブにある |
| 2 | **有休・特別休暇の数え方**を確かめる | 75 | ルールを README に書く |
| 3 | 勤怠シートのひな型の **#VALUE!** を直す（右側の計算欄。取り込みには影響しないが見た目が悪い） | 37 | ひな型にエラーがない |
| 4 | 1・2 の回答どおりに `aggregate/AggregationRules` とテストを直す | 36 | 自動テストが緑 |
| 5 | 12月分の**並行稼働**（手計算とシステムを照合） | 50 | 全員1円単位で一致 |

### 宮谷（社員管理・Google 連携）
| 順 | やること | WBS | 終わりの目安 |
|---|---|---|---|
| 1 | 指輪が `google/` に足した `saveHtmlAsPdf`（明細PDF）と `sendMail`（メール）を**読んで確認**する | 46 | 気になる点を指輪に伝えた |
| 2 | 社員登録 → 勤怠表のコピー → 本人への共有を**本物の Google で**確かめる。注意：個人の Gmail ではサービスアカウントはファイルを作れない（保存容量がない）。指輪からもらうシステム専用アカウントの鍵 `kintai_system.json` を使う（docs/GOOGLE_ACCOUNT.md） | 45 | 1人登録して勤怠表が本人に共有される |
| 3 | **全社員の個人フォルダ**（明細の保存先）を作り、社員管理の「個人フォルダの URL」に入れる | 69 | 全員分入っている |
| 4 | 本番サーバーの候補を調べる（社外の社労士も入れること、PostgreSQL、鍵の置き場所） | 48 | 候補と費用を課題タブに書いた |

### 全員
- 毎週の進捗確認（15分）までに、WBS の自分の行を更新しておく
- 自分の PC で動かすときは README の「管理画面の開き方」。ログインは `yamamoto` / `1111`。社労士として試すときは Chrome のシークレットウィンドウで `syaroushi` / `1111`
- 困ったら、エラーの画面と「何をしたか」を課題タブに書く

## 管理画面の開き方（自分のPC）

### 全体のイメージ
```
ブラウザ ─> http://localhost:5123  … ターミナル2：React（画面）
                 │ /api/... は自動で中継（frontend/vite.config.js）
                 ▼
            http://localhost:5124  … ターミナル1：Java（API・データ）
```
- **ブラウザで開くのは 5123 だけ。** 5124 は開かなくてよいが、**動かしておく**（止まっていると画面に「エラーが起きました」と出る）
- ターミナルは **2つ** 使う。どちらも使い終わるまで閉じない
- 本番では React を Java の中に入れるので、Java 1つ・ポート1つで動く（下の「本番用にまとめる」）

> **大事：PowerShell を開いた直後は `C:\Users\自分の名前` にいる。**
> 必ず最初に `cd` でプロジェクトのフォルダへ移動する（しないと「not a git repository」「.\gradlew は認識されません」と出る）。
> 下の例は `C:\Users\自分の名前\ProjectSummerWars` に置いた場合。別の場所なら `~\ProjectSummerWars` をその場所に読み替える。

---

### いちばん簡単な開き方（おすすめ）：start.ps1
最初の1回の準備（下の「最初の1回だけ」）が終わっていれば、毎回これだけでよい。
```
cd ~\ProjectSummerWars
.\start.ps1
```
- 自動で `git pull`（最新を取る）→ `npm install` → Java の窓・React の窓・「自動で最新を取る」窓の3つを開き、ブラウザで http://localhost:5123 を開く
- **「自動で最新を取る」窓は1分ごとに `git pull` する。** だれかが push すると、1分以内に自分の PC も最新になる
  - 画面（React）の変更：ブラウザにそのまま出る
  - Java の変更：窓に「★ Java が変わりました」と出るので、Java の窓で Ctrl+C → Y → `.\gradlew bootRun`
- 終わるときは3つの窓を閉じる
- 「スクリプトの実行が無効」と出たら、1回だけ `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned`

### 変更したら：save.ps1 で GitHub に送る（push）
**push しないと、ほかの人には届かない。** 保存（Ctrl+S）やコミットだけでは自分の PC の中だけ。
```
cd ~\ProjectSummerWars
.\save.ps1 "【横田担当】残業のルールを直しました"
```
- 自動で コミット → ほかの人の最新を取り込む → push まで行う。ほかの人の PC には1分以内に入る
- **Eclipse の場合**：プロジェクトを右クリック →「チーム」→「コミット」→ メッセージを書いて「コミットおよびプッシュ」（または上の `.\save.ps1`）
- **AI に書かせた場合**：AI が変えたファイルを確かめてから `.\save.ps1 "【〇〇担当】何をしたか"`
- 自分の担当外のファイルは変えない。鍵ファイル・パスワードは入れない（.gitignore 済み）

---

### 最初の1回だけ（準備）
**① Java 21・Node.js・Git を入れる**（PowerShell）
```
winget install EclipseAdoptium.Temurin.21.JDK
winget install OpenJS.NodeJS.LTS
winget install Git.Git
```
入れたら PowerShell を**全部閉じて開き直す**。`java -version` で 21、`node -v` で v20 以上が出ればOK。Gradle は入れなくてよい。
Mac は `brew install --cask temurin@21` と `brew install node git`。

**② コードを取ってくる**
```
cd ~
git clone https://github.com/yokota-work793/ProjectSummerWars.git
```

---

### 毎回（作業のはじめ）
最新を取る（更新）のも、この手順に入っている。毎回このとおりにやれば、いつも最新で開ける。

**ターミナル1：Java（API・5124）**
```
cd ~\ProjectSummerWars
git pull
.\gradlew bootRun
```
- `<====---> 80% EXECUTING  > :bootRun` と出たまま止まって見えれば **起動成功**（100% にはならない）
- このターミナルは閉じない。Ctrl + C や「バッチ ジョブを終了しますか」で Y を押すと止まる

**ターミナル2：React（画面・5123）** ＝ PowerShell の「＋」で新しいタブを開く
```
cd ~\ProjectSummerWars\frontend
npm install
npm run dev
```
- `npm install` は毎回やってよい（変わっていなければ数秒で終わる。他の人が部品を足したときもこれで揃う）
- `Local: http://localhost:5123/` と出たら起動成功

**ブラウザ**
1. **http://localhost:5123** を開く
2. ユーザー名 `yamamoto`／パスワード `1111` でログイン（社労士は `syaroushi`、経理は `keiri`。パスワードはすべて `1111`）

**終わるとき**：両方のターミナルで `Ctrl + C` →「Y」

---

### 変えたものを画面に出す（反映）
| 変えたもの | やること |
|---|---|
| 画面（`frontend/src/...`） | 保存するだけ。ブラウザが自動で変わる |
| Java（`src/main/java/...`）・`application.yml` | ターミナル1を `Ctrl + C`→Y で止めて `.\gradlew bootRun` → ブラウザを F5 |
| DB の表（`db/migration/`） | Java を起動し直す。エラーなら下の「うまくいかないとき」の data を消す |
| `vite.config.js`・`package.json` | ターミナル2を止めて `npm install` → `npm run dev` |

反映できたら、テスト（ルートで `.\gradlew test`）が通るのを確かめてから commit・push する。

---

### うまくいかないとき
| 出たもの | 原因と直し方 |
|---|---|
| `not a git repository`／`.\gradlew は認識されません` | フォルダが違う。`cd ~\ProjectSummerWars` してからやり直す |
| `cd : パス ...\frontend\frontend が存在しない` | もう frontend にいる。`cd frontend` は飛ばしてよい |
| `'vite' は…認識されていません` | `npm install` をしていない。frontend で `npm install` → `npm run dev` |
| `JAVA_HOME is not set` | Java を入れたあと PowerShell を開き直していない。全部閉じて開き直す |
| `npm` が見つからない | Node.js を入れて PowerShell を開き直す。「スクリプトの実行が無効」なら `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned` を1回 |
| `BUILD FAILED`（bootRun） | 上にスクロールして `Caused by:` を見る。多いのは下の2つ |
| 　└ `Port 5124 was already in use` | 前の Java が別タブで動いている。そのタブで Ctrl + C、または `Get-NetTCPConnection -LocalPort 5124 \| % { Stop-Process -Id $_.OwningProcess -Force }` |
| 　└ `Flyway` / `Migration` のエラー | 自分のPCの試しデータが古い。Java を止めて ルートで `Remove-Item -Recurse -Force data` → 起動し直す |
| 画面は出るがログインできない／「エラーが起きました」 | ターミナル1（Java）が止まっている。起動し直す |
| localhost:5123 が開かない | ターミナル2（`npm run dev`）が止まっている |

`JAVA_HOME` が開き直しても直らないとき（その画面を閉じるまで有効）：
```
$env:JAVA_HOME = (Get-ChildItem "C:\Program Files\Eclipse Adoptium" -Directory | Select-Object -First 1).FullName
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
```

### 知っておくこと
- Google の鍵を入れていないので、勤怠シートは**仮データ**（平日 9:30〜18:30）で動く。本物の Google には何も書き込まない
- 画面で登録したデータは自分のPCの `data` フォルダだけに入る。Git には入らない
- `frontend/node_modules` と `src/main/resources/static` は Git に入れない

---

## 「完了」の基準（WBS のステータスを「完了」にしてよい条件）
次の4つがそろったら完了にする。1つでも欠けていたら「進行中」のまま。

| # | 条件 | 確かめ方 |
|---|---|---|
| 1 | テストを足した・直した | 変えた処理のテストがある（画面だけの変更は画面で動かす） |
| 2 | GitHub の自動テストが緑 | GitHub の「Actions」で、自分のコミットに緑のチェックが付いている |
| 3 | README を直した | 使い方・担当・やることが変わったら、そのフォルダの README.md に書いた |
| 4 | 画面で確認してもらった | 指輪に画面を見せて OK をもらった（社労士・山本さんに関わる所は本人にも） |

- 完了にしたら、WBS の「実績終了日」を入れ、進捗率を 100% にする
- 誰かの返事待ちで止まっているものは、WBS の「課題」タブに書く

## ログインと役割（だれが何を見られるか）
管理画面に入れるのは、登録した数人（社労士・山本さん・経理など）だけ。**ユーザー名はメールアドレス**で、役割によって見える画面が変わる。

| 役割 | 左のメニュー | できること |
|---|---|---|
| 管理（山本さん・指輪など） | 社員管理・給与計算・設定（ログインする人を含む） | 全部（取込〜給与計算・社労士へ回す・人の登録） |
| 社労士 | 給与計算 | 承認する・差し戻す |
| 経理 | 給与計算 | 振込済にする |

- 社労士・経理が社員管理や設定の URL を直接開いても、給与計算に戻される。API も Java 側で止める（403「この操作はできません」）
- 全員、左下の「パスワード変更」で自分のパスワードを変えられる
- 管理の人は、給与計算の画面で「確認用にほかの役割で見る」を選ぶと、社労士・経理の画面を確かめられる

### 最初からいる人と、ユーザー名・パスワードの変え方
| ユーザー名 | 名前 | 役割 | 最初のパスワード |
|---|---|---|---|
| `yamamoto` | 山本さん | 管理 | `1111` |
| `syaroushi` | 社労士 | 社労士 | `1111` |
| `keiri` | 経理 | 経理 | `1111` |

- 最初に起動したとき（ログインする人が1人もいないとき）だけ自動で作られる。demo のころに人を登録していた PC でも、この版で起動すると1回だけ消してから作り直す（V7）
- ユーザー名・パスワードを変える：`yamamoto` で入り、左の「設定」→ 下の「ログインする人」で「ユーザー名変更」「パスワード変更」。人を足すのも同じ所
- 自分のパスワードだけなら、左下の「パスワード変更」でも変えられる
- 本番では最初に全員のパスワードを `1111` から変えること
- 以前の `demo` は無くなった（環境変数 ADMIN_USER・ADMIN_PASSWORD を入れたときだけ、非常用の管理者として入れる）

## Eclipse で開く（Java 担当向け）
Eclipse は **Java（ターミナル1の代わり）** に使う。画面（React）は上の「ターミナル2」のまま。React の編集は VS Code がおすすめ。

### 最初の1回だけ
1. 「Eclipse IDE for Enterprise Java and Web Developers」（2024-03 以降）を入れる
2. 「ウィンドウ」→「設定」→「Java」→「インストール済みの JRE」→ Temurin 21（`C:\Program Files\Eclipse Adoptium\jdk-21…`）を追加してチェック
3. 「ファイル」→「インポート」→「Gradle」→「既存の Gradle プロジェクト」→ `ProjectSummerWars` フォルダを選ぶ →「完了」（Gradle 配布は「Gradle ラッパー」のまま）

### 毎回
1. **最新にする**：プロジェクトを右クリック →「チーム」→「プル」（またはターミナル1の `git pull`）
   - `build.gradle` が変わっていたら：右クリック →「Gradle」→「Gradle プロジェクトのリフレッシュ」
2. **Java を起動**：`src/main/java/app/kintai/KintaiApplication.java` を右クリック →「実行」→「Java アプリケーション」
   - コンソールに `Started KintaiApplication` と出たらOK（2回目からは緑の実行ボタン）
3. **画面を起動**：上の「ターミナル2」と同じ（`cd ~\ProjectSummerWars\frontend` → `npm install` → `npm run dev`）
4. ブラウザで http://localhost:5123

### Java を直したら
赤い四角（停止）→ 緑の実行ボタン → ブラウザを F5
- 止めずに2回起動すると `Port 5124 was already in use`。コンソールの赤い四角で古い方を止める
- テスト：`src/test/java` を右クリック →「実行」→「JUnit テスト」
- デバッグ：「実行」の代わりに「デバッグ」。行番号の左をダブルクリックで止める場所を置く
- Eclipse が作る `.project`・`.classpath`・`.settings/`・`bin/` は Git に入れない（.gitignore 済み）

---

## 本番用にまとめる（決まってから）
```
cd ~\ProjectSummerWars\frontend
npm run build
```
React が `src/main/resources/static` に入り、Java だけ（5124）で画面も API も出せる。

## Codespaces で開く（PCに入れられないとき）
1. GitHub の緑の「Code」→「Codespaces」→ 作成または既存を選ぶ
2. ターミナル1：`git pull` → `bash gradlew bootRun`
3. ターミナル2：`cd frontend` → `npm install` → `npm run dev`
4. 「ポート」タブの 5123 を開く
5. 終わったら Ctrl + C、Codespace も停止（止めないと無料枠が減る）

## Git の使い方（ぶつからないように）
1. 作業を始める前に `git pull`
2. 作業ごとにブランチを作る：`git switch -c 名前/作業内容`（例：`yokota/overtime-rule`）
3. こまめにコミット。メッセージは日本語で「何をしたか」を書く
4. `git push` して Pull Request を作り、だれか1人に見てもらってから main に入れる
5. Actions（自動テスト）が緑になってから入れる
- 鍵ファイル・パスワードは絶対にコミットしない

## 本番の設定（環境変数。本番に出すと決めてから用意する）
| 名前 | 中身 |
|---|---|
| DB_URL / DB_USER / DB_PASSWORD | PostgreSQL の接続先 |
| ADMIN_USER / ADMIN_PASSWORD | 非常用の管理者（ふだんは空）。ログインする人は画面「設定」で管理する |
| GOOGLE_CREDENTIALS | サービスアカウントの鍵ファイルの場所（鍵は Git に入れない） |
| SPRING_MAIL_HOST / SPRING_MAIL_USERNAME / SPRING_MAIL_PASSWORD | 社労士へのメール |
