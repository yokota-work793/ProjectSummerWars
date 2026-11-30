// 担当：指輪（給与計算）。変更する前に同じフォルダか担当フォルダの README.md を読み、担当外の人は担当者に相談する
package app.kintai.payroll;

import app.kintai.settings.AppSettings;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 給与計算の率（本人負担分）。画面「設定」で変えられる。空なら下の既定値（株式会社SyeeD 2026年9・10月の明細と同じ結果になる値）。
 * 率は「千分率（‰）」で持つ：48.35 なら 4.835%。
 */
public record PayrollRates(BigDecimal health, BigDecimal care, BigDecimal pension, BigDecimal employment, BigDecimal childSupport,
                           BigDecimal monthlyHours, boolean overtimeFloorHour) {

    public static final String HEALTH = "PAY_HEALTH_PERMIL";             // 健康保険（本人分）
    public static final String CARE = "PAY_CARE_PERMIL";                 // 介護保険（本人分・40〜64歳）
    public static final String PENSION = "PAY_PENSION_PERMIL";           // 厚生年金（本人分）
    public static final String EMPLOYMENT = "PAY_EMPLOYMENT_PERMIL";     // 雇用保険（本人分）
    public static final String SUPPORT = "PAY_SUPPORT_PERMIL";           // 子ども・子育て支援金（本人分）
    public static final String HOURS = "PAY_MONTHLY_HOURS";              // 月平均所定労働時間（残業単価の分母）
    public static final String OT_FLOOR = "PAY_OVERTIME_FLOOR_HOUR";     // 残業は月合計の1時間未満を切り捨てる（1=する）

    /** 既定値（明細から逆算：健保 9,670/200,000、厚年 18,300/200,000、雇用 1,076/215,389、支援金 230/200,000） */
    public static final Map<String, String> DEFAULTS = new LinkedHashMap<>();
    static {
        DEFAULTS.put(HEALTH, "48.35");
        DEFAULTS.put(CARE, "7.95");
        DEFAULTS.put(PENSION, "91.5");
        DEFAULTS.put(EMPLOYMENT, "5");
        DEFAULTS.put(SUPPORT, "1.15");
        DEFAULTS.put(HOURS, "160");
        DEFAULTS.put(OT_FLOOR, "1");
    }

    public static PayrollRates defaults() { return of(DEFAULTS::get); }

    public static PayrollRates from(AppSettings s) {
        return of(k -> { String v = s.get(k); return v.isBlank() ? DEFAULTS.get(k) : v; });
    }

    private static PayrollRates of(java.util.function.Function<String, String> g) {
        return new PayrollRates(dec(g.apply(HEALTH)), dec(g.apply(CARE)), dec(g.apply(PENSION)), dec(g.apply(EMPLOYMENT)),
                dec(g.apply(SUPPORT)), dec(g.apply(HOURS)), !"0".equals(g.apply(OT_FLOOR).trim()));
    }
    private static BigDecimal dec(String s) {
        try { return new BigDecimal(s.trim().replace(",", "")); } catch (RuntimeException e) { return BigDecimal.ZERO; }
    }
}
