// 担当：指輪（給与計算のテスト）。変更する前に src/test/README.md を読み、担当外の人は担当者に相談する
package app.kintai.payroll;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * どの社員でも合うかを確かめる。期待値はすべて手計算（電卓）で出した値。
 * 社会保険：標準報酬月額×率（‰）、50銭以下切り捨て・50銭超切り上げ。雇用保険：（課税支給＋通勤）×5‰ 切り捨て。
 * 所得税：令和8年分 月額表 甲欄（同梱の 2026.tsv）。
 */
class PayrollScenarioTest {
    static final IncomeTax TAX2026 = IncomeTax.forYear(2026, "");

    static PayrollCalculator.Input in(int base, int commute, int overtimeMin, int standard, int dependents, boolean care) {
        return new PayrollCalculator.Input(base, List.of(), commute, 0, 0, overtimeMin, 0, 0, 0, 20,
                standard, 0, dependents, care);
    }

    @Test
    void 四十五歳_介護保険あり_扶養0人() {
        var s = PayrollCalculator.calc(in(300000, 0, 0, 300000, 0, true), PayrollRates.defaults(), TAX2026);
        assertEquals(14505, s.hi());   // 300,000×4.835%
        assertEquals(2385, s.ci());    // 300,000×0.795%
        assertEquals(27450, s.pe());   // 300,000×9.15%
        assertEquals(345, s.sp());     // 300,000×0.115%
        assertEquals(1500, s.ui());    // 300,000×0.5%
        assertEquals(46185, s.soc());
        assertEquals(253815, s.taxBase());
        assertEquals(6220, s.it());    // 251,000〜254,000 の行・0人
        assertEquals(300000 - 46185 - 6220, s.net());
    }

    @Test
    void 扶養2人なら所得税の列が変わる() {
        var s = PayrollCalculator.calc(in(300000, 0, 0, 300000, 2, true), PayrollRates.defaults(), TAX2026);
        assertEquals(2980, s.it());    // 同じ行・2人
    }

    @Test
    void 残業10時間() {
        var s = PayrollCalculator.calc(in(200000, 15389, 600, 200000, 0, false), PayrollRates.defaults(), TAX2026);
        assertEquals(15625, s.ot());   // 200,000÷160×1.25×10時間
        assertEquals(215625, s.taxable());
        assertEquals(1155, s.ui());    // (215,625＋15,389)×0.5%＝1,155.07 切り捨て
        assertEquals(9670 + 18300 + 1155 + 230, s.soc());
        assertEquals(215625 - 29355, s.taxBase());
        assertEquals(3840, s.it());    // 185,000〜187,000 の行・0人
    }

    @Test
    void 五十銭の端数は切り捨て() {
        var s = PayrollCalculator.calc(in(190000, 0, 0, 190000, 0, false), PayrollRates.defaults(), TAX2026);
        assertEquals(9186, s.hi());    // 9,186.5 → 50銭以下なので切り捨て
        assertEquals(17385, s.pe());
        assertEquals(218, s.sp());     // 218.5 → 切り捨て
    }

    @Test
    void 厚生年金は上限65万円で計算する() {
        var s = PayrollCalculator.calc(in(1000000, 0, 0, 1000000, 0, false), PayrollRates.defaults(), TAX2026);
        assertEquals(59475, s.pe());   // 650,000×9.15%
        assertEquals(48350, s.hi());   // 健康保険は 1,000,000 のまま
    }

    @Test
    void 介護保険は40歳に達した月から65歳に達した月の前月まで() {
        var b = java.time.LocalDate.of(1986, 12, 15);   // 2026/12/14 に40歳に達する
        assertFalse(PayrollCalculator.careTarget(b, java.time.YearMonth.of(2026, 11)));
        assertTrue(PayrollCalculator.careTarget(b, java.time.YearMonth.of(2026, 12)));
        var first = java.time.LocalDate.of(1986, 12, 1); // 1日生まれは前の月（11/30）に達する
        assertTrue(PayrollCalculator.careTarget(first, java.time.YearMonth.of(2026, 11)));
        var old = java.time.LocalDate.of(1961, 12, 15);  // 2026/12/14 に65歳に達する → 12月からかからない
        assertTrue(PayrollCalculator.careTarget(old, java.time.YearMonth.of(2026, 11)));
        assertFalse(PayrollCalculator.careTarget(old, java.time.YearMonth.of(2026, 12)));
    }

    @Test
    void 家族手当は残業単価に入れない() {
        var in = new PayrollCalculator.Input(200000, List.of(new PayrollCalculator.Allowance("家族手当", 16000)), 0, 0, 0, 600, 0, 0, 0, 20,
                200000, 0, 0, false);
        assertEquals(15625, PayrollCalculator.calc(in, PayrollRates.defaults(), TAX2026).ot());   // 200,000÷160×1.25×10時間（家族手当は除く）
    }
}
