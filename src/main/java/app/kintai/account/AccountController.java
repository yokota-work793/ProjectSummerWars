// 担当：山川さん（ログイン）。変更する前に同じフォルダか担当フォルダの README.md を読み、担当外の人は担当者に相談する
package app.kintai.account;

import app.kintai.common.ApiMessage;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

/**
 * ログインする人の API。
 * ・GET /api/me：ログイン中の人（名前・役割）。だれでも
 * ・PUT /api/me/password：自分のパスワードを変える。だれでも
 * ・/api/users：ログインする人の一覧・登録・変更・削除。「管理」だけ（SecurityConfig で制限）
 */
@RestController
public class AccountController {
    private final AccountService service;
    public AccountController(AccountService service) { this.service = service; }

    @GetMapping("/api/me")
    public AccountService.UserView me(Principal p) { return service.me(p.getName()); }

    @PutMapping("/api/me/password")
    public ApiMessage password(Principal p, @RequestBody Map<String, String> body) {
        service.changeOwnPassword(p.getName(), body.get("current"), body.get("next"));
        return ApiMessage.of("パスワードを変えました。");
    }

    @GetMapping("/api/users")
    public List<AccountService.UserView> list() { return service.list(); }

    @PostMapping("/api/users")
    public ApiMessage create(@RequestBody AccountService.UserForm f) {
        var u = service.create(f);
        return ApiMessage.of(u.name() + "さん（" + u.roleLabel() + "）を登録しました。");
    }

    @PutMapping("/api/users/{id}")
    public ApiMessage update(@PathVariable long id, @RequestBody AccountService.UserForm f) {
        var u = service.update(id, f);
        return ApiMessage.of(u.name() + "さん（ユーザー名 " + u.username() + "）を保存しました。");
    }

    @DeleteMapping("/api/users/{id}")
    public ApiMessage delete(@PathVariable long id, Principal p) {
        service.delete(id, p.getName());
        return ApiMessage.of("削除しました。");
    }
}
