// 担当：指輪（給与計算）。変更する前に同じフォルダか担当フォルダの README.md を読み、担当外の人は担当者に相談する
package app.kintai.payroll;

import app.kintai.common.Ids;
import app.kintai.employee.Employee;
import app.kintai.employee.EmployeeRepository;
import app.kintai.google.GoogleWorkspace;
import app.kintai.settings.AppSettings;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 明細を PDF にして Google Drive に保存する。保存先は社員の「個人フォルダ」、空なら設定の「明細の保存先フォルダ」（PAY_PDF_FOLDER）。
 * ファイル名：報酬明細書_2026-09_0001_氏名.pdf
 * 保存した PDF は、社員に登録したメールアドレスへ「閲覧者」で共有する（Google から本人に通知メールが届く）。
 */
@Service
public class PayslipArchive {
    public static final String FOLDER_KEY = "PAY_PDF_FOLDER";
    private final PayrollService payroll;
    private final GoogleWorkspace google;
    private final AppSettings settings;
    private final EmployeeRepository employees;

    public PayslipArchive(PayrollService payroll, GoogleWorkspace google, AppSettings settings, EmployeeRepository employees) {
        this.payroll = payroll; this.google = google; this.settings = settings; this.employees = employees;
    }

    /** sharedTo：共有したメールアドレス（共有できなかったときは空） */
    public record Saved(String no, String name, String url, String sharedTo) {}
    public record Result(List<Saved> saved, List<String> errors, boolean fake) {}

    private String company() {
        String c = settings.get("PAY_COMPANY_NAME");
        return c == null || c.isBlank() ? "株式会社SyeeD" : c;
    }

    public Result save(String ym, List<List<String>> rows) {
        String common = Ids.of(settings.get(FOLDER_KEY));
        Map<String, PayrollCalculator.Slip> slips = payroll.calc(ym, rows);
        List<Saved> saved = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        for (List<String> r : rows) {
            if (r.size() < 3) continue;
            String no = r.get(1), name = r.get(2);
            PayrollCalculator.Slip s = slips.get(no);
            if (s == null) continue;
            String file = "報酬明細書_" + ym + "_" + no + "_" + name;
            Optional<Employee> emp = employees.findByEmployeeNoAndDeletedAtIsNull(no);
            // 保存先：社員の「個人フォルダ」があればそこ、なければ設定の「明細の保存先フォルダ」
            String folder = emp.map(Employee::getFolderUrl).map(Ids::of).orElse(common);
            if (folder == null) { errors.add(name + "：個人フォルダも設定の「明細の保存先フォルダ」も空なので保存していません"); continue; }
            String url;
            try {
                url = google.saveHtmlAsPdf(file, PayslipHtml.of(ym, r, s, company()), folder);
            } catch (RuntimeException e) {
                errors.add(name + "：PDF を保存できません（" + e.getMessage() + "）");
                continue;
            }
            String email = emp.map(Employee::getEmail).orElse("");
            String sharedTo = "";
            if (email.isBlank()) errors.add(name + "：メールアドレスが登録されていないので共有していません");
            else {
                try { google.share(Ids.of(url), email, "reader"); sharedTo = email; }
                catch (RuntimeException e) { errors.add(name + "：" + email + " に共有できません（" + e.getMessage() + "）"); }
            }
            saved.add(new Saved(no, name, url, sharedTo));
        }
        return new Result(saved, errors, google.isFake());
    }
}
