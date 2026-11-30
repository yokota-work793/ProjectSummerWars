# expense：交通費・経費　担当：山川

Google フォームの回答シートから、「承認」が TRUE の金額を社員番号ごと・月ごとに合計する。

| ファイル | 中身 |
|---|---|
| ExpenseTotals | 回答シートの行から合計を出す（見出しの名前で列を探す） |
| ExpenseService | 「設定」に登録した回答シートを読む |

## やること
- [ ] 交通費・経費フォームを用意する（既存のフォームでもよい）。質問に「社員番号」「利用日」「金額」を入れる
- [ ] 回答シートに「承認」列を足し、山本さんがチェックする運用を決める
- [ ] 画面「設定」に、フォームと回答シートのURLを登録する
- [ ] 承認をシステムの画面でできるようにするか決める（するなら承認の表を作り、ここで読む）


## 担当内容（山川さん）
- 上の「やること」を上から順に進める
- このフォルダのファイルを変えたら、対応するテストも足す
- 他の人の担当フォルダを変えたいときは、自分で直さずに担当者へ伝える（Issue か Pull Request に名前を書く）

## 作業のしかた（画面が React になってから）
- 画面は `frontend/`（React・指輪）にある。このフォルダは Java 側で、画面の HTML はもう Java にはない（Thymeleaf は廃止）
- 動かす：ターミナル1で `cd ~\ProjectSummerWars` → `git pull` → `.\gradlew bootRun`（Eclipse なら KintaiApplication を「実行」）、ターミナル2で `cd ~\ProjectSummerWars\frontend` → `npm install` → `npm run dev` → ブラウザで http://localhost:5123（`yamamoto` / `1111`）。`80% EXECUTING` で止まって見えれば起動成功
- Java を変えたら：Java を止めて起動し直す → ブラウザを F5。テストは Eclipse でテストファイルを右クリック →「JUnit テスト」か `.\gradlew test`
- 手順の詳細・エラーが出たとき・Eclipse はルートの README.md
- 画面で確かめるときは「設定」で回答シートのURLを登録 →「月次集計」→「② 集計する」で交通費・経費の列に入る
- 画面の変更は要らない（金額は月次集計の列として出る）。承認の画面を作るときは指輪に相談

## AIへの指示プロンプト（コピーして使う）
AI（Claude など）に作業を頼むときは、下をそのまま貼り、「今回やりたいこと」だけ書き換えてください。

```
あなたは「勤怠・給与集計システム」（GitHub: yokota-work793/ProjectSummerWars。Java 21 / Spring Boot 3（API） / React + Vite（画面・frontend/） / Flyway / Gradle）の開発を手伝うアシスタントです。
私は山川で、担当は「交通費・経費」です。

# 今回やりたいこと
（例）回答シートの「承認」列が TRUE の行だけ合計していることを、テストで確かめたい。

# 必ず守ること
- 変更してよいのは、私の担当範囲の次のファイル・フォルダだけです：
  - src/main/java/app/kintai/monthly/
  - src/main/java/app/kintai/expense/
  - src/main/java/app/kintai/config/SecurityConfig.java
  - src/main/resources/db/migration/（新しい V6__ 以降のファイルを足すだけ）
  - src/test/java/app/kintai/monthly/
  - src/test/java/app/kintai/expense/
- 担当範囲の外のファイルは絶対に変更しないでください。範囲外の変更が必要なときは、コードを書き換えずに「どの担当者の、どのファイルを、なぜ、どう変えてほしいか」を提案として文章で出してください。
- 既にある db/migration の SQL（V1〜V5）は変更しないでください。
- 鍵ファイル・パスワード・URL をコードに直接書かないでください（URL やメールは画面「設定」に保存する作りです）。
- 変更したら、対応するテストを足すか直し、`gradle test` が通る形にしてください。
- 作業の前に、担当フォルダの README.md を読んでください。
- 変更したファイルの一覧と、何をなぜ変えたかを日本語で説明してください。
```
