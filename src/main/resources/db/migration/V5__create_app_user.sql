-- 管理画面にログインする人（社労士・山本さん・経理など数人）。ユーザー名は登録したメールアドレス
-- 役割 role：ADMIN＝管理（社員・設定・給与計算） / SR＝社労士（承認・差し戻し） / ACCOUNTING＝経理（振込）
CREATE TABLE app_user (
  id             BIGSERIAL    PRIMARY KEY,
  username       VARCHAR(200) NOT NULL UNIQUE,
  display_name   VARCHAR(100) NOT NULL,
  role           VARCHAR(20)  NOT NULL,
  password_hash  VARCHAR(200) NOT NULL,
  enabled        BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);
