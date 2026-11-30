// 担当：指輪（給与計算）。変更する前に同じフォルダか担当フォルダの README.md を読み、担当外の人は担当者に相談する
package app.kintai.payroll;

import java.time.YearMonth;
import java.util.*;

/**
 * 明細1人分を、会社の「報酬明細書」と同じ並びの HTML にする（Google ドキュメント経由で PDF にする）。
 * 勤怠（出勤日数・勤務時間・残業…）・支給・控除を、項目名の行と金額の行の組で並べる。0 の欄は空にする（会社の明細と同じ）。
 * row は月次集計の行（MonthlyColumns の並び）：1=社員番号 2=氏名 3=所属 8=出勤日数 9=総労働 10=残業 11=深夜 13=休日出勤 14=休日深夜 15=有給（日）
 */
public final class PayslipHtml {
    private PayslipHtml() {}

    private static final String LINE = "#29abe2", HEAD = "#ffffcc", TEXT = "#1a9ad6", VALUE = "#808080";
    /** 会社の明細と同じ明朝体。Google ドキュメントは外側の指定を引き継がないので、すべての欄に付ける */
    private static final String FONT = "font-family:'Noto Serif JP';";
    private static final String BORDER = FONT + "border:2px solid #29abe2;padding:2px 4px;";

    public static String of(String ym, List<String> row, PayrollCalculator.Slip s, String company) {
        YearMonth m = YearMonth.parse(ym);
        String no = cell(row, 1), name = cell(row, 2), dept = cell(row, 3);

        // 手当は名前で欄に入れる。どれにも当たらないものは空いている欄に名前ごと出す
        Map<String, Integer> al = new LinkedHashMap<>();
        s.allowances().forEach(a -> al.merge(a.name(), a.amount(), Integer::sum));
        Integer yaku = take(al, "役職"), kazoku = take(al, "家族"), jutaku = take(al, "住宅");
        String extraName = al.isEmpty() ? "" : String.join("・", al.keySet());
        int extra = al.values().stream().mapToInt(Integer::intValue).sum();

        var b = new StringBuilder();
        String serif = FONT;
        b.append("<html><head><meta charset=\"UTF-8\"></head><body style=\"").append(serif).append("color:").append(TEXT).append(";font-size:10pt\">");
        // 上段：左に社員No・所属・氏名、右に年月と会社名（会社の明細と同じ並び）
        b.append("<table style=\"width:100%;border-collapse:collapse\"><tr>")
         .append("<td style=\"border:0;width:60%;vertical-align:top\">")
         .append("<table style=\"border-collapse:collapse\"><tr>").append(cellW("社員No", 1)).append(cellW("所属", 1)).append(cellW("氏名", 1)).append("</tr>")
         .append("<tr>").append(td(no, "color:#000;padding:8px 4px")).append(td(dept, "color:#000")).append(td(name, "color:#000;font-weight:bold")).append("</tr></table></td>")
         .append("<td style=\"").append(FONT).append("border:0;text-align:right;vertical-align:top\">令和").append(m.getYear() - 2018).append("年　　").append(m.getMonthValue()).append("月分<br><br>")
         .append(esc(company)).append("</td></tr></table>");
        // 表題と線
        b.append("<p style=\"").append(FONT).append("margin:60px 0 10px 24px;font-size:26pt;color:").append(LINE).append("\">報酬明細書</p>")
         .append("<hr style=\"border:0;border-top:1px solid #000\">");
        // 氏名欄（氏所名属）
        b.append("<table style=\"border-collapse:collapse;margin-left:24px\"><tr>")
         .append(cellW("氏所<br>名属", 2)).append(cellW("社員No", 1)).append(cellW("所属", 1)).append(cellW("氏名", 1))
         .append("</tr><tr>").append(td(no, "")).append(td(dept, "")).append(td(name, "")).append("</tr></table><br>");

        // 勤怠・支給・控除
        b.append("<table style=\"border-collapse:collapse;margin-left:24px\">");
        section(b, "勤<br>怠", "#cfe8fc",
                new String[]{"出勤日数", "休日出勤", "欠勤日数", "遅刻早退", "有給休暇", "", ""},
                new String[]{days(cell(row, 8)), "", "", "", days(cell(row, 15)), "", ""},
                new String[]{"勤務時間", "普通残業", "深夜残業", "休日出勤", "休日深夜", "", ""},
                new String[]{hours(cell(row, 9)), hours(cell(row, 10)), hours(cell(row, 11)), hours(cell(row, 13)), hours(cell(row, 14)), "", ""}, null);
        section(b, "支<br>給", "#ccf5fb",
                new String[]{"基本給", "役職手当", "家族手当", "住宅手当", "欠勤控除", "立替経費", extraName},
                new String[]{n(s.base()), n(yaku), n(kazoku), n(jutaku), "", n(s.exp()), n(extra)},
                new String[]{"時間外手当", "休日出勤手当", "インセンティブ", "通勤手当", "課税支給額", "非課税支給額", "総支給額"},
                new String[]{n(s.ot()), "", n(s.incentive()), n(s.comm()), n(s.taxable()), n(s.nontax()), n(s.gross())}, null);
        section(b, "控<br>除", "#d4f7d4",
                new String[]{"健康保険", "厚生年金", "雇用保険", "介護保険料", "支援金", "社会保険合計", "課税対象額"},
                new String[]{n(s.hi()), n(s.pe()), n(s.ui()), n(s.ci()), n(s.sp()), n(s.soc()), n(s.taxBase())},
                new String[]{"所得税", "住民税", "欠勤控除", "", "控除合計", "差引支給額", null},
                new String[]{n(s.it()), n(s.rt()), "", "", n(s.ded()), n(s.net()), null}, "差引支給額");
        b.append("</table>");
        if (s.itEstimated()) b.append("<p style=\"").append(FONT).append("color:#333;font-size:9pt\">※所得税は税額表にない額のため概算です</p>");
        b.append("</body></html>");
        return b.toString();
    }

    /** 4行（項目・金額・項目・金額）で1つの区分。lastWide の項目は2欄ぶんの幅にする */
    private static void section(StringBuilder b, String title, String color, String[] h1, String[] v1, String[] h2, String[] v2, String lastWide) {
        b.append("<tr><td rowspan=\"4\" style=\"").append(BORDER).append("background:").append(color).append(";text-align:center;width:50px\">").append(title).append("</td>");
        heads(b, h1, lastWide); b.append("</tr><tr>"); values(b, v1, h1, lastWide); b.append("</tr><tr>");
        heads(b, h2, lastWide); b.append("</tr><tr>"); values(b, v2, h2, lastWide); b.append("</tr>");
    }
    private static void heads(StringBuilder b, String[] h, String wide) {
        for (String x : h) { if (x == null) continue; b.append(th(x, 1, x.equals(wide) ? 2 : 1)); }
    }
    private static void values(StringBuilder b, String[] v, String[] h, String wide) {
        for (int i = 0; i < v.length; i++) {
            if (v[i] == null) continue;
            boolean w = h[i] != null && h[i].equals(wide);
            b.append("<td").append(w ? " colspan=\"2\"" : "").append(" style=\"").append(BORDER).append("text-align:right;color:").append(VALUE).append(";width:84px;font-size:9pt\">")
             .append(esc(v[i])).append("</td>");
        }
    }

    private static String th(String t) { return th(t, 1, 1); }
    private static String th(String t, int rows, int cols) { return th(t, rows, cols, ""); }
    private static String th(String t, int rows, int cols, String style) {
        return "<td" + (rows > 1 ? " rowspan=\"" + rows + "\"" : "") + (cols > 1 ? " colspan=\"" + cols + "\"" : "")
                + " style=\"" + BORDER + "background:" + (t.equals("差引支給額") ? "#d9d9d9" : HEAD) + ";text-align:center;font-size:9pt;white-space:nowrap;" + style + "\">" + t + "</td>";
    }
    /** 氏所名属の欄（白地） */
    private static String cellW(String t, int rows) {
        return "<td" + (rows > 1 ? " rowspan=\"" + rows + "\"" : "") + " style=\"" + BORDER + "text-align:center;width:" + (t.equals("氏名") ? "170" : "80") + "px\">" + t + "</td>";
    }
    private static String td(String t, String style) { return "<td style=\"" + BORDER + "text-align:center;" + style + "\">" + esc(t) + "</td>"; }

    private static Integer take(Map<String, Integer> m, String key) {
        Integer v = null;
        for (var it = m.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            if (e.getKey().contains(key)) { v = (v == null ? 0 : v) + e.getValue(); it.remove(); }
        }
        return v;
    }
    private static String n(Integer v) { return v == null || v == 0 ? "" : String.valueOf(v); }
    private static String days(String s) {
        try { double d = Double.parseDouble(s.isBlank() ? "0" : s); return d == 0 ? "" : (d == Math.floor(d) ? String.valueOf((long) d) : String.valueOf(d)) + "日"; }
        catch (NumberFormatException e) { return ""; }
    }
    private static String hours(String s) {
        // 「144:00」のように24時間を超える合計もそのまま読む（TimeText は時刻用で 24時で折り返すため使わない）
        var mt = java.util.regex.Pattern.compile("^(\\d+):(\\d{2})").matcher(s == null ? "" : s.trim());
        Integer min = mt.find() ? Integer.parseInt(mt.group(1)) * 60 + Integer.parseInt(mt.group(2)) : null;
        if (min == null || min == 0) return "";
        double h = min / 60.0;
        return (h == Math.floor(h) ? String.valueOf((long) h) : String.valueOf(Math.round(h * 100) / 100.0)) + "時間";
    }
    private static String cell(List<String> r, int i) { return r != null && i < r.size() && r.get(i) != null ? r.get(i).trim() : ""; }
    static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
