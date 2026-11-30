// 担当：山川さん（ログイン）。変更する前に同じフォルダか担当フォルダの README.md を読み、担当外の人は担当者に相談する
package app.kintai.account;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 最初の起動（ログインする人がまだ1人もいないとき）だけ、3人を作る。パスワードはすべて 1111。
 * ・yamamoto：山本さん（管理）　・syaroushi：社労士（社労士）　・keiri：経理（経理）
 * ユーザー名とパスワードは、画面「設定」の「ログインする人」で変える。1人でも登録済みなら何もしない。
 */
@Component
public class InitialUsers implements ApplicationRunner {
    static final String FIRST_PASSWORD = "1111";
    private final AppUserRepository repo;
    private final PasswordEncoder enc;

    public InitialUsers(AppUserRepository repo, PasswordEncoder enc) { this.repo = repo; this.enc = enc; }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (repo.count() > 0) return;
        String pw = enc.encode(FIRST_PASSWORD);
        repo.save(new AppUser("yamamoto", "山本さん", Role.ADMIN.name(), pw));
        repo.save(new AppUser("syaroushi", "社労士", Role.SR.name(), pw));
        repo.save(new AppUser("keiri", "経理", Role.ACCOUNTING.name(), pw));
    }
}
