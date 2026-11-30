// 担当：指輪（給与計算）。変更する前に同じフォルダか担当フォルダの README.md を読み、担当外の人は担当者に相談する
package app.kintai.payroll;

import app.kintai.common.Ids;
import app.kintai.google.GoogleWorkspace;
import app.kintai.settings.AppSettings;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 明細を PDF にして Google Drive の「明細の保存先フォルダ」（設定 PAY_PDF_FOLDER）に保存する。
 * ファイル名：報酬明細書_2026-09_0001_氏名.pdf
 */
@Service
public class PayslipArchive {
    public static final String FOLDER_KEY = "PAY_PDF_FOLDER";
    private final PayrollService payroll;
    private final GoogleWorkspace google;
    private final AppSettings settings;

    public PayslipArchive(PayrollService payroll, GoogleWorkspace google, AppSettings settings) {
        this.payroll = payroll; this.google = google; this.settings = settings;
    }

    public record Saved(String no, String name, String url) {}
    public record Result(List<Saved> saved, List<String> errors, boolean fake) {}

    public Result save(String ym, List<List<String>> rows) {
        String folder = Ids.of(settings.get(FOLDER_KEY));
        if (folder == null) throw new app.kintai.common.BusinessException("folder", "設定の「明細の保存先フォルダ」に Google Drive のフォルダの URL を入れてください");
        Map<String, PayrollCalculator.Slip> slips = payroll.calc(ym, rows);
        List<Saved> saved = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        for (List<String> r : rows) {
            if (r.size() < 3) continue;
            String no = r.get(1), name = r.get(2);
            PayrollCalculator.Slip s = slips.get(no);
            if (s == null) continue;
            String file = "報酬明細書_" + ym + "_" + no + "_" + name;
            try {
                saved.add(new Saved(no, name, google.saveHtmlAsPdf(file, PayslipHtml.of(ym, no, name, s), folder)));
            } catch (RuntimeException e) {
                errors.add(name + "：" + e.getMessage());
            }
        }
        return new Result(saved, errors, google.isFake());
    }
}
