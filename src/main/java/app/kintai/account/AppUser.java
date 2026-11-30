// 担当：山川さん（ログイン）。変更する前に同じフォルダか担当フォルダの README.md を読み、担当外の人は担当者に相談する
package app.kintai.account;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** 管理画面にログインする人（ユーザー名＝メールアドレス） */
@Entity
@Table(name = "app_user")
public class AppUser {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true) private String username;
    @Column(name = "display_name", nullable = false) private String displayName;
    @Column(nullable = false) private String role;
    @Column(name = "password_hash", nullable = false) private String passwordHash;
    private boolean enabled = true;
    @Column(name = "created_at", nullable = false) private LocalDateTime createdAt = LocalDateTime.now();

    protected AppUser() {}
    public AppUser(String username, String displayName, String role, String passwordHash) {
        this.username = username; this.displayName = displayName; this.role = role; this.passwordHash = passwordHash;
    }
    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getDisplayName() { return displayName; }
    public String getRole() { return role; }
    public String getPasswordHash() { return passwordHash; }
    public boolean isEnabled() { return enabled; }
    void setUsername(String v) { username = v; }
    void setDisplayName(String v) { displayName = v; }
    void setRole(String v) { role = v; }
    void setPasswordHash(String v) { passwordHash = v; }
    void setEnabled(boolean v) { enabled = v; }
}
