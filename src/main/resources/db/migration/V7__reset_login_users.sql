-- demo のころに登録した「ログインする人」を1回だけ消す（このあと起動時に yamamoto・syaroushi・keiri が作られる。account/InitialUsers）
-- Flyway は1つの DB で1回しか実行しないので、あとで足した人やユーザー名の変更は消えない
DELETE FROM app_user;
