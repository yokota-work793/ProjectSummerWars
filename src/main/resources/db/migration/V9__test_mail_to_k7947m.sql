-- 試しの間のお知らせメールの送り先（社労士・山本さん）を k7947m@gmail.com に変える（2026/12/3 指輪）。
-- 画面「設定」で自分で変えていた場合は触らない（前の試し用アドレスのときだけ変える）。本番は設定画面で本人のアドレスにする
UPDATE app_setting SET setting_value = 'k7947m@gmail.com'
 WHERE setting_key IN ('MAIL_TO', 'MAIL_ADMIN') AND setting_value = 'sashiwa0713naoto@gmail.com';
