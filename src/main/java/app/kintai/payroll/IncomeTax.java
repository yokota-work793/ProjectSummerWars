// 担当：指輪（給与計算）。変更する前に同じフォルダか担当フォルダの README.md を読み、担当外の人は担当者に相談する
package app.kintai.payroll;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * 所得税（源泉徴収税額表・月額表・甲欄）。
 * ・国税庁の月額表（甲欄）を年分ごとに resources/tax/2026.tsv・2027.tsv として持っている（令和8年分・令和9年分）。支払う年の表で引く
 * ・画面「設定」に税額表（国税庁の月額表の Excel から「以上・未満・扶養0人〜7人」の列を貼る。タブ区切り）を貼ると、その表で引く（明細と同じ値になる）
 * ・表が無い・表の範囲外のときは「電子計算機等を使用して計算する方法」の式で計算し、概算として知らせる
 */
public final class IncomeTax {
    public static final String TABLE_KEY = "PAY_TAX_TABLE";

    record Row(int from, int to, int[] tax) {}
    private final List<Row> rows;

    private IncomeTax(List<Row> rows) { this.rows = rows; }

    /** 税額表の文字（1行に「以上,未満,扶養0,扶養1,…」。カンマかタブ区切り。数字でない行は飛ばす） */
    public static IncomeTax parse(String text) {
        List<Row> rows = new ArrayList<>();
        if (text != null) for (String line : text.split("\\R")) {
            String l = line.replace("\"", "").replace("円", "");
            String[] c = l.contains("\t") ? l.split("\t") : l.split(",");   // Excel から貼るとタブ区切り（数字のカンマはそのまま）
            try {
                int from = num(c[0]), to = num(c[1]);
                int[] tax = new int[8];
                for (int i = 0; i < 8 && i + 2 < c.length; i++) tax[i] = num(c[i + 2]);
                rows.add(new Row(from, to, tax));
            } catch (RuntimeException e) { /* 見出しなど */ }
        }
        return new IncomeTax(rows);
    }
    private static int num(String s) { return Integer.parseInt(s.trim().replace(",", "").replace("，", "")); }

    public boolean hasTable() { return !rows.isEmpty(); }

    private static final java.util.Map<Integer, IncomeTax> BUILT_IN = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * 支払う年の税額表。設定に貼った表（override）があればそれを使い、無ければ同梱の表（その年が無ければ一番近い前の年）。
     * 例：2026年に支払う給与＝令和8年分、2027年1月以降に支払う給与＝令和9年分
     */
    public static IncomeTax forYear(int year, String override) {
        if (override != null && !override.isBlank()) return parse(override);
        for (int y = year; y >= 2026; y--) {
            IncomeTax t = BUILT_IN.computeIfAbsent(y, IncomeTax::load);
            if (t.hasTable()) return t;
        }
        return parse("");
    }
    private static IncomeTax load(int year) {
        try (var in = IncomeTax.class.getResourceAsStream("/tax/" + year + ".tsv")) {
            return parse(in == null ? "" : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
        } catch (java.io.IOException e) {
            return parse("");
        }
    }

    /** 結果（amount＝税額、estimated＝表で引けず式で出した概算） */
    public record Result(int amount, boolean estimated) {}

    /** taxable＝社会保険料を引いたあとの課税対象額、dependents＝扶養親族の数 */
    public Result calc(int taxable, int dependents) {
        if (taxable <= 0) return new Result(0, false);
        int d = Math.max(0, Math.min(7, dependents));
        if (!rows.isEmpty() && taxable < rows.get(0).from()) return new Result(0, false);   // 表の一番上より少ない＝0円（令和8年分は105,000円未満）
        for (Row r : rows) if (taxable >= r.from() && taxable < r.to()) return new Result(r.tax()[d], false);
        return new Result(formula(taxable, dependents), true);
    }

    /** 電子計算機等を使用して計算する方法（月額）。給与所得控除・基礎控除・扶養控除を引いて税率をかけ、復興税込み・10円未満切り捨て */
    static int formula(int a, int dependents) {
        long ded;
        if (a <= 135416) ded = 45834;
        else if (a <= 149999) ded = ceil(a * 0.40 - 8333);
        else if (a <= 299999) ded = ceil(a * 0.30 + 6667);
        else if (a <= 549999) ded = ceil(a * 0.20 + 36667);
        else if (a <= 708330) ded = ceil(a * 0.10 + 91667);
        else ded = 162500;
        long basic = 48334;
        long dep = 31667L * Math.max(0, dependents);
        long b = Math.max(0, (a - ded - basic - dep) / 1000 * 1000);
        double tax;
        if (b <= 162500) tax = b * 0.05105;
        else if (b <= 275000) tax = b * 0.10210 - 8296;
        else if (b <= 579166) tax = b * 0.20420 - 36374;
        else if (b <= 750000) tax = b * 0.23483 - 54113;
        else if (b <= 1500000) tax = b * 0.33693 - 130688;
        else if (b <= 3333333) tax = b * 0.40840 - 237893;
        else tax = b * 0.45945 - 408061;
        return (int) (BigDecimal.valueOf(tax).setScale(0, RoundingMode.HALF_UP).longValue() / 10 * 10);
    }
    private static long ceil(double v) { return (long) Math.ceil(v); }
}
