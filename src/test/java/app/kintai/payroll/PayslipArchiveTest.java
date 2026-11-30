// 担当：指輪（給与計算のテスト）。変更する前に src/test/README.md を読み、担当外の人は担当者に相談する
package app.kintai.payroll;

import app.kintai.employee.Employee;
import app.kintai.employee.EmployeeRepository;
import java.util.Optional;
import app.kintai.google.FakeGoogleWorkspace;
import app.kintai.settings.AppSettings;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

/** 明細を PDF にして Drive に保存する */
class PayslipArchiveTest {
    static PayrollCalculator.Slip slip() {
        return PayrollCalculator.calc(PayrollCalculatorTest.input(30), PayrollRates.defaults(), PayrollCalculatorTest.TABLE);
    }

    static List<String> row(String no, String name) {
        List<String> r = new ArrayList<>(java.util.Collections.nCopies(26, ""));
        r.set(0, "2026-09"); r.set(1, no); r.set(2, name);
        return r;
    }

    @Test
    void HTMLに名前と差引支給額が入り_記号はエスケープされる() {
        List<String> r = row("S-015", "指輪<直人>");
        r.set(8, "21"); r.set(9, "168:00"); r.set(10, "0:30");
        String html = PayslipHtml.of("2026-09", r, slip(), "株式会社SyeeD");
        assertTrue(html.contains("令和8年") && html.contains("9月分"));
        assertTrue(html.contains("指輪&lt;直人&gt;"));
        assertTrue(html.contains(">182843<"));      // 差引支給額（会社の明細と同じくカンマなし）
        assertTrue(html.contains(">21日<"));
        assertTrue(html.contains(">168時間<"));
        assertTrue(html.contains(">0.5時間<"));
        assertTrue(html.contains("所得税"));
    }

    @Test
    void 保存先フォルダに1人1つのPDFを保存する() {
        AppSettings settings = mock(AppSettings.class);
        when(settings.get(PayslipArchive.FOLDER_KEY)).thenReturn("https://drive.google.com/drive/folders/1AbCdEfGhIjKlMnOpQrStUvWxYz012345");
        PayrollService payroll = mock(PayrollService.class);
        when(payroll.calc(any(), anyList())).thenReturn(Map.of("0001", slip(), "0002", slip()));
        EmployeeRepository repo = mock(EmployeeRepository.class);
        Employee e = mock(Employee.class);
        when(e.getEmail()).thenReturn("yubiwa@example.com");
        when(repo.findByEmployeeNoAndDeletedAtIsNull("0001")).thenReturn(Optional.of(e));
        when(repo.findByEmployeeNoAndDeletedAtIsNull("0002")).thenReturn(Optional.empty());
        var r = new PayslipArchive(payroll, new FakeGoogleWorkspace(), settings, repo)
                .save("2026-09", List.of(row("0001", "指輪"), row("0002", "宮谷"), row("0003", "計算なし")));
        assertEquals(2, r.saved().size());
        assertEquals("yubiwa@example.com", r.saved().get(0).sharedTo());
        assertEquals("", r.saved().get(1).sharedTo());
        assertEquals(1, r.errors().size());   // 宮谷さん（0002）はメール未登録で共有できない
        assertTrue(r.fake());
        assertTrue(r.saved().get(0).url().startsWith("https://drive.google.com/file/d/"));
    }

    @Test
    void 個人フォルダも保存先フォルダも空なら保存しない() {
        AppSettings settings = mock(AppSettings.class);
        when(settings.get(PayslipArchive.FOLDER_KEY)).thenReturn("");
        PayrollService payroll = mock(PayrollService.class);
        when(payroll.calc(any(), anyList())).thenReturn(Map.of("0001", slip()));
        EmployeeRepository repo = mock(EmployeeRepository.class);
        when(repo.findByEmployeeNoAndDeletedAtIsNull("0001")).thenReturn(Optional.empty());
        var r = new PayslipArchive(payroll, new FakeGoogleWorkspace(), settings, repo).save("2026-09", List.of(row("0001", "指輪")));
        assertTrue(r.saved().isEmpty());
        assertEquals(1, r.errors().size());
    }
}
