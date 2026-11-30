// 担当：指輪（給与計算）。変更する前に同じフォルダか担当フォルダの README.md を読み、担当外の人は担当者に相談する
package app.kintai.payroll;

import app.kintai.google.GoogleWorkspace;
import app.kintai.settings.AppSettings;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * 給与計算の段階が変わったときのお知らせメール。
 * 宛先：sr＝社労士（設定 MAIL_TO）、admin＝山本さん（設定 MAIL_ADMIN）。
 * 送り方：SPRING_MAIL_HOST があればそのメールサーバー、なければ Google の鍵の本人の Gmail（gmail.send の許可が要る）。
 */
@Service
public class PayrollNotifier {
    private final AppSettings settings;
    private final GoogleWorkspace google;
    private final ObjectProvider<JavaMailSender> smtp;

    public PayrollNotifier(AppSettings settings, GoogleWorkspace google, ObjectProvider<JavaMailSender> smtp) {
        this.settings = settings; this.google = google; this.smtp = smtp;
    }

    /** 送った宛先を返す。送れなければ BusinessException（画面に出す） */
    public String send(String toRole, String subject, String body) {
        String key = "sr".equals(toRole) ? AppSettings.MAIL_TO : AppSettings.MAIL_ADMIN;
        String to = settings.get(key);
        String who = "sr".equals(toRole) ? "社労士" : "山本さん";
        if (to.isBlank()) throw new app.kintai.common.BusinessException("mail", "設定で" + who + "のメールアドレスを入れてください");
        try {
            JavaMailSender s = smtp.getIfAvailable();
            if (s != null) {
                var m = new SimpleMailMessage();
                m.setTo(to); m.setSubject(subject); m.setText(body);
                s.send(m);
            } else {
                if (google.isFake()) throw new IllegalStateException("Google の鍵が指定されていないため、メールを送れません");
                google.sendMail(to, subject, body);
            }
        } catch (RuntimeException e) {
            throw new app.kintai.common.BusinessException("mail", who + "へのメールを送れませんでした：" + e.getMessage());
        }
        return to;
    }
}
