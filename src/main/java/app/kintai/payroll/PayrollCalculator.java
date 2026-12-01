// 担当：指輪（給与計算）。変更する前に同じフォルダか担当フォルダの README.md を読み、担当外の人は担当者に相談する
package app.kintai.payroll;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * 1人×1か月の給与計算（報酬明細書の並び）。株式会社SyeeD の 2026年9・10月の明細と同じ結果になることをテストで確かめている。
 *
 * 支給：基本給＋手当＋時間外手当（残業×1.25・深夜×0.25・休日×1.35・休日深夜×1.60）＋インセンティブ＝課税支給額
 *       通勤手当（非課税）＋立替経費（非課税）
 * 控除：健康保険・介護保険・厚生年金・支援金＝標準報酬月額×率（50銭以下切り捨て・50銭超切り上げ）
 *       雇用保険＝（課税支給額＋通勤手当）×率（1円未満切り捨て）
 *       所得税＝（課税支給額−社会保険合計）を税額表（甲欄）で引く、住民税＝社員ごとの月額
 */
public final class PayrollCalculator {
    private PayrollCalculator() {}

    /** 計算に使う値 */
    public record Input(int base, List<Allowance> allowances, int commute, int expenses, int incentive,
                        int overtimeMin, int nightMin, int holidayMin, int holidayNightMin, int workDays,
                        int standardMonthly, int residentTax, int dependents, boolean careTarget) {}
    public record Allowance(String name, int amount) {}

    /** 明細（画面の項目名にそろえる） */
    public record Slip(int base, List<Allowance> allowances, int ot, int incentive, int comm, int exp,
                       int taxable, int nontax, int gross,
                       int standard, int hi, int ci, int pe, int ui, int sp, int soc, int taxBase,
                       int it, boolean itEstimated, int rt, int ded, int net, List<String> notes) {}

    public static Slip calc(Input in, PayrollRates r, IncomeTax tax) {
        List<String> notes = new ArrayList<>();
        int allowances = in.allowances().stream().mapToInt(Allowance::amount).sum();

        // 時間外手当：単価＝（基本給＋手当）÷月平均所定労働時間。
        // 労働基準法で割増の基礎に入れない手当（家族手当・別居手当・子女教育手当・通勤手当）は除く
        int otBase = in.base() + in.allowances().stream()
                .filter(a -> a.name() == null || !(a.name().contains("家族") || a.name().contains("別居") || a.name().contains("子女教育") || a.name().contains("通勤")))
                .mapToInt(Allowance::amount).sum();
        BigDecimal hourly = r.monthlyHours().signum() > 0
                ? BigDecimal.valueOf(otBase).divide(r.monthlyHours(), 6, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        int over = in.overtimeMin(), night = in.nightMin(), hol = in.holidayMin(), holNight = in.holidayNightMin();
        if (r.overtimeFloorHour()) {
            if (over % 60 != 0) notes.add("残業 " + over / 60 + "時間" + over % 60 + "分のうち1時間未満は切り捨てて計算しました");
            over = over / 60 * 60; night = night / 60 * 60; hol = hol / 60 * 60; holNight = holNight / 60 * 60;
        }
        BigDecimal ot = hourly.multiply(BigDecimal.valueOf(over * 1.25 + night * 0.25 + hol * 1.35 + holNight * 1.60))
                .divide(BigDecimal.valueOf(60), 0, RoundingMode.HALF_UP);
        int otPay = ot.intValue();

        int taxable = in.base() + allowances + otPay + in.incentive();
        int nontax = in.commute() + in.expenses();
        int gross = taxable + nontax;

        // 社会保険（標準報酬月額。社員ごとに決まっていなければ、課税支給額＋通勤手当から等級表で決める）
        int standard = in.standardMonthly() > 0 ? in.standardMonthly() : StandardMonthly.health(taxable + in.commute());
        if (in.standardMonthly() <= 0) notes.add("標準報酬月額が社員管理に入っていないため、今月の支給額から仮に " + String.format("%,d", standard) + "円としました");
        int hi = social(standard, r.health());
        int ci = in.careTarget() ? social(standard, r.care()) : 0;
        int pe = social(StandardMonthly.pension(standard), r.pension());
        int sp = social(standard, r.childSupport());
        int ui = BigDecimal.valueOf(taxable + in.commute()).multiply(r.employment())
                .divide(BigDecimal.valueOf(1000), 0, RoundingMode.DOWN).intValue();
        int soc = hi + ci + pe + ui + sp;

        int taxBase = Math.max(0, taxable - soc);
        IncomeTax.Result t = tax.calc(taxBase, in.dependents());
        if (t.estimated()) notes.add("所得税は税額表が未登録（または範囲外）のため、計算式で出した概算です（設定に税額表を貼ると明細と同じ値になります）");
        int rt = in.residentTax();
        int ded = soc + t.amount() + rt;

        return new Slip(in.base(), in.allowances(), otPay, in.incentive(), in.commute(), in.expenses(), taxable, nontax, gross,
                standard, hi, ci, pe, ui, sp, soc, taxBase, t.amount(), t.estimated(), rt, ded, gross - ded, notes);
    }

    /** 介護保険の対象か：40歳に達した月から65歳に達した月の前月まで（達した日＝誕生日の前日） */
    public static boolean careTarget(java.time.LocalDate birth, java.time.YearMonth month) {
        return !month.isBefore(java.time.YearMonth.from(birth.plusYears(40).minusDays(1)))
                && month.isBefore(java.time.YearMonth.from(birth.plusYears(65).minusDays(1)));
    }

    /** 社会保険料の本人分：標準報酬月額×率（‰）。50銭以下切り捨て、50銭超切り上げ */
    static int social(int standard, BigDecimal permil) {
        BigDecimal v = BigDecimal.valueOf(standard).multiply(permil).divide(BigDecimal.valueOf(1000), 2, RoundingMode.HALF_UP);
        return v.setScale(0, RoundingMode.HALF_DOWN).intValue();
    }
}
