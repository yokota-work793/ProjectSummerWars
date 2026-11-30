# account：ログインする人と役割　担当：山川（ログイン）

| ファイル | 中身 |
|---|---|
| Role | 役割：ADMIN＝管理 / SR＝社労士 / ACCOUNTING＝経理 |
| AppUser / AppUserRepository | ログインする人（表 app_user。ユーザー名は半角英数字、パスワードは暗号化して保存） |
| AccountService | ログインの確認・登録・変更（ユーザー名・パスワードも）・削除・自分のパスワード変更 |
| InitialUsers | 最初の起動で yamamoto（管理）・syaroushi（社労士）・keiri（経理）を作る。パスワードは 1111 |
| AccountController | GET /api/me、PUT /api/me/password、/api/users（管理だけ） |

## 役割ごとにできること
| 役割 | 見られる画面 | できること |
|---|---|---|
| 管理（山本さん・指輪など） | 社員管理・給与計算・設定・ログインする人 | 全部 |
| 社労士 | 給与計算だけ | 承認・差し戻し |
| 経理 | 給与計算だけ | 振込済にする |

- 使える API の制限は config/SecurityConfig.java（`/api/employees`・`/api/settings`・`/api/users` と、給与計算の取込・送信は「管理」だけ）
- ユーザー名・パスワードは画面「設定」の「ログインする人」で変える
- 環境変数 ADMIN_USER / ADMIN_PASSWORD を入れたときだけ、その人は表に無くても「管理」で入れる（非常用。ふだんは空）

## やること
- [ ] 本番前に全員のパスワードを 1111 から変える
- [ ] 給与計算の状態（承認・振込）を Java に保存したら、承認は SR、振込は ACCOUNTING だけが API を呼べるようにする
