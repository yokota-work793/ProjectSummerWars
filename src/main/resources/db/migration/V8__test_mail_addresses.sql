-- 試しに動かす間のメールアドレス（社労士・山本さん）。まだ入っていないときだけ入れる。
-- 本番では、画面「設定」で本人のメールアドレスに必ず変えること（本番切り替えの手順書にも書いてある）
INSERT INTO app_setting (setting_key, setting_value)
SELECT 'MAIL_TO', 'sashiwa0713naoto@gmail.com' WHERE NOT EXISTS (SELECT 1 FROM app_setting WHERE setting_key = 'MAIL_TO');
INSERT INTO app_setting (setting_key, setting_value)
SELECT 'MAIL_ADMIN', 'sashiwa0713naoto@gmail.com' WHERE NOT EXISTS (SELECT 1 FROM app_setting WHERE setting_key = 'MAIL_ADMIN');
