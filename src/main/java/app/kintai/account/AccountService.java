// 担当：山川さん（ログイン）。変更する前に同じフォルダか担当フォルダの README.md を読み、担当外の人は担当者に相談する
package app.kintai.account;

import app.kintai.common.BusinessException;
import app.kintai.common.NotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.regex.Pattern;

/**
 * ログインする人の登録と、ログインの確認。
 * ・登録した人（app_user 表）は、メールアドレスとパスワードでログインし、役割（Role）で使える画面が変わる
 * ・環境変数 ADMIN_USER / ADMIN_PASSWORD の人は、表に無くても「管理」でログインできる（最初の登録用・締め出し防止）
 */
@Service
public class AccountService implements UserDetailsService {
    private static final Pattern MAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    static final int MIN_PASSWORD = 8;

    private final AppUserRepository repo;
    private final PasswordEncoder enc;
    private final String adminUser;
    private final String adminPassword;

    public AccountService(AppUserRepository repo, PasswordEncoder enc,
                          @Value("${app.admin-user}") String adminUser, @Value("${app.admin-password}") String adminPassword) {
        this.repo = repo; this.enc = enc; this.adminUser = adminUser; this.adminPassword = adminPassword;
    }

    /** 画面に返す1人分（パスワードは返さない） */
    public record UserView(Long id, String username, String name, String role, String roleLabel, boolean enabled) {
        static UserView of(AppUser u) {
            return new UserView(u.getId(), u.getUsername(), u.getDisplayName(), u.getRole(), Role.valueOf(u.getRole()).label(), u.isEnabled());
        }
    }
    /** 登録・変更の入力（password は空なら変えない） */
    public record UserForm(String username, String name, String role, String password, Boolean enabled) {}

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        if (username != null && username.equals(adminUser)) {
            return User.withUsername(adminUser).password(enc.encode(adminPassword)).roles(Role.ADMIN.name()).build();
        }
        AppUser u = repo.findByUsernameIgnoreCase(username == null ? "" : username.trim())
                .orElseThrow(() -> new UsernameNotFoundException(username));
        return User.withUsername(u.getUsername()).password(u.getPasswordHash())
                .roles(u.getRole()).disabled(!u.isEnabled()).build();
    }

    /** ログイン中の人の名前と役割（/api/me） */
    @Transactional(readOnly = true)
    public UserView me(String username) {
        if (username.equals(adminUser)) return new UserView(null, adminUser, "管理者（初期）", Role.ADMIN.name(), Role.ADMIN.label(), true);
        return repo.findByUsernameIgnoreCase(username).map(UserView::of)
                .orElse(new UserView(null, username, username, Role.ADMIN.name(), Role.ADMIN.label(), true));
    }

    @Transactional(readOnly = true)
    public List<UserView> list() { return repo.findAllByOrderByIdAsc().stream().map(UserView::of).toList(); }

    @Transactional
    public UserView create(UserForm f) {
        String mail = f.username() == null ? "" : f.username().trim().toLowerCase();
        if (!MAIL.matcher(mail).matches()) throw new BusinessException("username", "メールアドレスの形で入れてください");
        if (mail.equalsIgnoreCase(adminUser) || repo.existsByUsernameIgnoreCase(mail))
            throw new BusinessException("username", "このメールアドレスはもう登録されています");
        String name = required(f.name(), "name", "名前を入れてください");
        String role = role(f.role());
        checkPassword(f.password());
        AppUser u = new AppUser(mail, name, role, enc.encode(f.password()));
        if (f.enabled() != null) u.setEnabled(f.enabled());
        return UserView.of(repo.save(u));
    }

    @Transactional
    public UserView update(long id, UserForm f) {
        AppUser u = repo.findById(id).orElseThrow(() -> new NotFoundException("その人は登録されていません"));
        if (f.name() != null) u.setDisplayName(required(f.name(), "name", "名前を入れてください"));
        boolean losesAdmin = Role.ADMIN.name().equals(u.getRole()) && u.isEnabled()
                && ((f.role() != null && !Role.ADMIN.name().equals(f.role())) || Boolean.FALSE.equals(f.enabled()));
        if (losesAdmin) keepOneAdmin();
        if (f.role() != null) u.setRole(role(f.role()));
        if (f.enabled() != null) u.setEnabled(f.enabled());
        if (f.password() != null && !f.password().isEmpty()) { checkPassword(f.password()); u.setPasswordHash(enc.encode(f.password())); }
        return UserView.of(u);
    }

    @Transactional
    public void delete(long id, String me) {
        AppUser u = repo.findById(id).orElseThrow(() -> new NotFoundException("その人は登録されていません"));
        if (u.getUsername().equalsIgnoreCase(me)) throw new BusinessException(null, "自分自身は消せません");
        if (Role.ADMIN.name().equals(u.getRole()) && u.isEnabled()) keepOneAdmin();
        repo.delete(u);
    }

    /** 自分のパスワードを変える（いまのパスワードの確認つき） */
    @Transactional
    public void changeOwnPassword(String username, String current, String next) {
        if (username.equals(adminUser)) throw new BusinessException(null, "初期の管理者のパスワードは環境変数 ADMIN_PASSWORD で変えます");
        AppUser u = repo.findByUsernameIgnoreCase(username).orElseThrow(() -> new NotFoundException("その人は登録されていません"));
        if (current == null || !enc.matches(current, u.getPasswordHash())) throw new BusinessException("current", "いまのパスワードが違います");
        checkPassword(next);
        u.setPasswordHash(enc.encode(next));
    }

    /** 初期の管理者（環境変数）がいるので本来は締め出されないが、登録した管理が0人にならないようにする */
    private void keepOneAdmin() {
        if (repo.countByRoleAndEnabledTrue(Role.ADMIN.name()) <= 1 && (adminPassword == null || adminPassword.isBlank()))
            throw new BusinessException("role", "管理の人が0人になるので変えられません");
    }

    private static String required(String v, String field, String msg) {
        if (v == null || v.isBlank()) throw new BusinessException(field, msg);
        return v.trim();
    }
    private static String role(String r) {
        if (r == null || !Role.exists(r)) throw new BusinessException("role", "役割を選んでください");
        return r;
    }
    private static void checkPassword(String p) {
        if (p == null || p.length() < MIN_PASSWORD) throw new BusinessException("password", "パスワードは" + MIN_PASSWORD + "文字以上にしてください");
    }
}
