// 担当：指輪（給与計算）。変更する前に同じフォルダか担当フォルダの README.md を読み、担当外の人は担当者に相談する
package app.kintai.payroll;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 給与計算の API。POST /api/payroll/calc：{ym, rows（月次集計の行）} → {社員番号: 明細}。見るだけなので全員使える */
@RestController
@RequestMapping("/api/payroll")
public class PayrollController {
    private final PayrollService service;
    public PayrollController(PayrollService service) { this.service = service; }

    public record CalcRequest(String ym, List<List<String>> rows) {}

    @PostMapping("/calc")
    public Map<String, PayrollCalculator.Slip> calc(@RequestBody CalcRequest req) { return service.calc(req.ym(), req.rows()); }
}
