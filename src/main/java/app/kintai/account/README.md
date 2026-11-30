# account：ログインする人と役割　担当：山川（ログイン）

| ファイル | 中身 |
|---|---|
| Role | 役割：ADMIN＝管理 / SR＝社労士 / ACCOUNTING＝経理 |
| AppUser / AppUserRepository | ログインする人（表 app_user。ユーザー名＝メールアドレス、パスワードは暗号化して保存） |
| AccountService | ログインの確認・登録・変更・削除・自分のパスワード変更 |
| AccountController | GET /api/me、PUT /api/me/password、/api/users（管理だけ） |

## 役割ごとにできること
| 役割 | 見られる画面 | できること |
|---|---|---|
| 管理（山本さん・指輪など） | 社員管理・給与計算・設定・ログインする人 | 全部 |
| 社労士 | 給与計算だけ | 承認・差し戻し |
| 経理 | 給与計算だけ | 振込済にする |

- 使える API の制限は config/SecurityConfig.java（`/api/employees`・`/api/settings`・`/api/users` と、給与計算の取込・送信は「管理」だけ）
- 環境変数 ADMIN_USER / ADMIN_PASSWORD の人（開発では `demo` / `1111`）は、表に無くても「管理」でログインできる。最初の人を登録するのに使う

## やること
- [ ] 本番前に ADMIN_PASSWORD を必ず変える
- [ ] 給与計算の状態（承認・振込）を Java に保存したら、承認は SR、振込は ACCOUNTING だけが API を呼べるようにする
