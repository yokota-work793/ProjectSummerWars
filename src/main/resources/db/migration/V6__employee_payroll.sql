-- 給与計算に使う社員ごとの値（社員管理で入れる）
-- standard_monthly_pay：標準報酬月額（0＝未登録。年金事務所から届く決定通知の額）
-- resident_tax：住民税の月額（市区町村から届く特別徴収の額。6月〜翌5月）
-- dependents：扶養親族等の数（扶養控除等申告書）
-- birth_date：生年月日（40〜64歳は介護保険がかかる）
ALTER TABLE employee ADD COLUMN standard_monthly_pay INTEGER NOT NULL DEFAULT 0;
ALTER TABLE employee ADD COLUMN resident_tax         INTEGER NOT NULL DEFAULT 0;
ALTER TABLE employee ADD COLUMN dependents           INTEGER NOT NULL DEFAULT 0;
ALTER TABLE employee ADD COLUMN birth_date           DATE;

-- 設定に所得税の税額表（月額表を貼り付け）を入れるため、設定の値を長くできるようにする
ALTER TABLE app_setting ALTER COLUMN setting_value SET DATA TYPE VARCHAR(100000);
