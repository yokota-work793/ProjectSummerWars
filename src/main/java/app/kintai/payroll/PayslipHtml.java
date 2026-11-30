// 担当：指輪（給与計算）。変更する前に同じフォルダか担当フォルダの README.md を読み、担当外の人は担当者に相談する
package app.kintai.payroll;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/** 明細1人分を「報酬明細書」の HTML にする（Google ドキュメント経由で PDF にするため、表だけの簡単な形） */
public final class PayslipHtml {
    private PayslipHtml() {}

    public static String of(String ym, String no, String name, PayrollCalculator.Slip s) {
        YearMonth m = YearMonth.parse(ym);
        List<String[]> pay = new ArrayList<>();
        pay.add(new String[]{"基本給", yen(s.base())});
        s.allowances().forEach(a -> pay.add(new String[]{a.name(), yen(a.amount())}));
        if (s.ot() > 0) pay.add(new String[]{"時間外手当", yen(s.ot())});
        if (s.incentive() > 0) pay.add(new String[]{"インセンティブ", yen(s.incentive())});
        pay.add(new String[]{"通勤手当（非課税）", yen(s.comm())});
        if (s.exp() > 0) pay.add(new String[]{"立替精算（非課税）", yen(s.exp())});
        List<String[]> ded = new ArrayList<>();
        ded.add(new String[]{"健康保険", yen(s.hi())});
        if (s.ci() > 0) ded.add(new String[]{"介護保険", yen(s.ci())});
        ded.add(new String[]{"厚生年金", yen(s.pe())});
        ded.add(new String[]{"雇用保険", yen(s.ui())});
        if (s.sp() > 0) ded.add(new String[]{"子ども・子育て支援金", yen(s.sp())});
        ded.add(new String[]{"所得税" + (s.itEstimated() ? "（概算）" : ""), yen(s.it())});
        ded.add(new String[]{"住民税", yen(s.rt())});

        var b = new StringBuilder();
        b.append("<html><head><meta charset=\"UTF-8\"></head><body style=\"font-family:sans-serif\">");
        b.append("<h2>報酬明細書　").append(m.getYear()).append("年").append(m.getMonthValue()).append("月分</h2>");
        b.append("<p>社員番号 ").append(esc(no)).append("　").append(esc(name)).append(" 様</p>");
        table(b, "支給", pay, "総支給額", yen(s.gross()));
        table(b, "控除", ded, "控除合計", yen(s.ded()));
        b.append("<h3>差引支給額　").append(yen(s.net())).append("円</h3>");
        b.append("</body></html>");
        return b.toString();
    }

    private static void table(StringBuilder b, String title, List<String[]> rows, String totalLabel, String total) {
        b.append("<h3>").append(title).append("</h3><table border=\"1\" cellpadding=\"4\" style=\"border-collapse:collapse\">");
        for (String[] r : rows) b.append("<tr><td>").append(esc(r[0])).append("</td><td align=\"right\">").append(r[1]).append("円</td></tr>");
        b.append("<tr><td><b>").append(totalLabel).append("</b></td><td align=\"right\"><b>").append(total).append("円</b></td></tr></table>");
    }

    private static String yen(int v) { return String.format("%,d", v); }
    static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
