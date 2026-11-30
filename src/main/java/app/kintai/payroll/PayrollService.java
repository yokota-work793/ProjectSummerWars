// 担当：指輪（給与計算）。変更する前に同じフォルダか担当フォルダの README.md を読み、担当外の人は担当者に相談する
package app.kintai.payroll;

import app.kintai.common.TimeText;
import app.kintai.employee.Employee;
import app.kintai.employee.EmployeeRepository;
import app.kintai.settings.AppSettings;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.time.YearMonth;
import java.util.*;

/**
 * 月次集計の行（MonthlyColumns の並び）と社員の給与計算用の値から、明細を作る。
 * 行の並び：1=社員番号 6=基本給 8=出勤日数 10=残業 11=深夜 13=休日出勤 14=休日深夜 17=通勤 18=住宅 19=固定手当 20=固定手当名 21=インセンティブ 23=交通費精算 24=経費精算
 */
@Service
public class PayrollService {
    public static final String PAY_OFFSET = "PAY_PAY_MONTH_OFFSET";
    private final EmployeeRepository employees;
    private final AppSettings settings;

    public PayrollService(EmployeeRepository employees, AppSettings settings) { this.employees = employees; this.settings = settings; }

    @Transactional(readOnly = true)
    public Map<String, PayrollCalculator.Slip> calc(String ym, List<List<String>> rows) {
        PayrollRates rates = PayrollRates.from(settings);
        // 所得税は「支払う年」の税額表で引く。支払いは翌月（設定 PAY_PAY_MONTH_OFFSET で変更。0＝当月払い）
        int offset = 1;
        try { String o = settings.get(PAY_OFFSET); if (!o.isBlank()) offset = Integer.parseInt(o.trim()); } catch (NumberFormatException ignore) { }
        IncomeTax tax = IncomeTax.forYear(YearMonth.parse(ym).plusMonths(offset).getYear(), settings.get(IncomeTax.TABLE_KEY));
        LocalDate monthEnd = YearMonth.parse(ym).atEndOfMonth();
        Map<String, PayrollCalculator.Slip> out = new LinkedHashMap<>();
        for (List<String> r : rows) {
            if (r.size() < 25) continue;
            String no = r.get(1);
            Optional<Employee> e = employees.findByEmployeeNoAndDeletedAtIsNull(no);
            List<PayrollCalculator.Allowance> al = new ArrayList<>();
            if (num(r.get(18)) > 0) al.add(new PayrollCalculator.Allowance("住宅手当", num(r.get(18))));
            if (e.isPresent() && !e.get().getAllowances().isEmpty())
                e.get().getAllowances().forEach(a -> al.add(new PayrollCalculator.Allowance(a.getName(), a.getAmount())));
            else if (num(r.get(19)) > 0)
                al.add(new PayrollCalculator.Allowance(r.get(20).isBlank() ? "固定手当" : r.get(20), num(r.get(19))));
            boolean care = e.map(Employee::getBirthDate).map(b -> { int age = Period.between(b, monthEnd).getYears(); return age >= 40 && age < 65; }).orElse(false);
            var in = new PayrollCalculator.Input(num(r.get(6)), al, num(r.get(17)), num(r.get(23)) + num(r.get(24)), num(r.get(21)),
                    min(r.get(10)), min(r.get(11)), min(r.get(13)), min(r.get(14)), num(r.get(8)),
                    e.map(Employee::getStandardMonthlyPay).orElse(0), e.map(Employee::getResidentTax).orElse(0),
                    e.map(Employee::getDependents).orElse(0), care);
            out.put(no, PayrollCalculator.calc(in, rates, tax));
        }
        return out;
    }

    private static int num(String s) {
        try { return (int) Double.parseDouble(s == null || s.isBlank() ? "0" : s.replace(",", "")); } catch (NumberFormatException e) { return 0; }
    }
    private static int min(String s) { Integer v = TimeText.toMinutes(s); return v == null ? 0 : v; }
}
