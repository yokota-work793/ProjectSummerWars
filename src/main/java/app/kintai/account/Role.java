// 担当：山川さん（ログイン）。変更する前に同じフォルダか担当フォルダの README.md を読み、担当外の人は担当者に相談する
package app.kintai.account;

import java.util.Arrays;

/** 役割。画面のメニューと、使える API がこれで変わる */
public enum Role {
    ADMIN("管理"),          // 社員管理・設定・ログインする人の登録・給与計算（取込〜計算・回す）
    SR("社労士"),           // 給与計算の承認・差し戻し（見るだけ＋承認）
    ACCOUNTING("経理");     // 承認済みの給与の振込（見るだけ＋振込済にする）

    private final String label;
    Role(String label) { this.label = label; }
    public String label() { return label; }

    public static boolean exists(String s) { return Arrays.stream(values()).anyMatch(r -> r.name().equals(s)); }
}
