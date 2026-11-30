// 担当：指輪（給与計算のテスト）。変更する前に src/test/README.md を読み、担当外の人は担当者に相談する
package app.kintai.payroll;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 株式会社SyeeD 指輪直人 2026年9月分・10月分の報酬明細書と同じ金額になること */
class PayrollCalculatorTest {
    // 令和8年分 月額表（甲欄）のうち、明細で使う行の扶養0人の欄だけ（Excel から貼った形＝タブ区切り）
    static final IncomeTax TABLE = IncomeTax.parse("以上\t未満\t0人\n170,000\t173,000\t3,270\n");

    static PayrollCalculator.Input input(int overtimeMin) {
        return new PayrollCalculator.Input(200000, List.of(), 15389, 0, 0, overtimeMin, 0, 0, 0, 19,
                200000, 0, 0, false);
    }

    @Test
    void 九月分_残業30分は1時間未満なので時間外手当0() {
        var s = PayrollCalculator.calc(input(30), PayrollRates.defaults(), TABLE);
        assertEquals(0, s.ot());
        assertEquals(200000, s.taxable());
        assertEquals(15389, s.nontax());
        assertEquals(215389, s.gross());
        assertEquals(9670, s.hi());
        assertEquals(18300, s.pe());
        assertEquals(1076, s.ui());
        assertEquals(0, s.ci());
        assertEquals(230, s.sp());
        assertEquals(29276, s.soc());
        assertEquals(170724, s.taxBase());
        assertEquals(3270, s.it());
        assertFalse(s.itEstimated());
        assertEquals(32546, s.ded());
        assertEquals(182843, s.net());
    }

    @Test
    void 十月分_残業なし() {
        var s = PayrollCalculator.calc(input(0), PayrollRates.defaults(), TABLE);
        assertEquals(215389, s.gross());
        assertEquals(32546, s.ded());
        assertEquals(182843, s.net());
    }

    @Test
    void 残業2時間なら時間外手当が付く() {
        var s = PayrollCalculator.calc(input(120), PayrollRates.defaults(), TABLE);
        assertEquals(3125, s.ot());   // 200,000 ÷ 160時間 × 1.25 × 2時間
    }

    @Test
    void 税額表が無ければ式で概算し知らせる() {
        var s = PayrollCalculator.calc(input(0), PayrollRates.defaults(), IncomeTax.parse(""));
        assertTrue(s.itEstimated());
        assertTrue(s.it() > 0);
        assertFalse(s.notes().isEmpty());
    }

    @Test
    void 同梱の国税庁の月額表で引ける() {
        assertEquals(3270, IncomeTax.forYear(2026, "").calc(170724, 0).amount());   // 令和8年分：9月・10月の明細と同じ
        assertFalse(IncomeTax.forYear(2026, "").calc(170724, 0).estimated());
        assertEquals(3090, IncomeTax.forYear(2027, "").calc(170724, 0).amount());   // 令和9年分（2027年1月支払いから）
        assertEquals(0, IncomeTax.forYear(2026, "").calc(104999, 0).amount());
        assertEquals(170, IncomeTax.forYear(2026, "").calc(105000, 0).amount());
        assertEquals(3090, IncomeTax.forYear(2030, "").calc(170724, 0).amount());   // 表が無い年は一番近い前の年の表
    }

    @Test
    void 標準報酬月額の等級() {
        assertEquals(200000, StandardMonthly.health(200000));
        assertEquals(220000, StandardMonthly.health(215389));
        assertEquals(88000, StandardMonthly.pension(58000));
    }
}
