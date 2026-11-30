// 担当：宮谷さん（Google連携）。変更する前に同じフォルダか担当フォルダの README.md を読み、担当外の人は担当者に相談する
package app.kintai.google;

import java.util.List;

/**
 * Google（スプレッドシート・ドライブ）を触る窓口。
 * 本番は GoogleRestWorkspace（サービスアカウント）、鍵がないときは FakeGoogleWorkspace（仮データ）が動く。
 * ID は URL の …/d/XXXX の部分（common.Ids.of で取り出す）。
 */
public interface GoogleWorkspace {
    /** 表示どおりの文字で読む。range は「'2026年12月'!B11:G41」の形 */
    List<List<String>> readValues(String spreadsheetId, String range);

    /** シート名の一覧 */
    List<String> sheetTitles(String spreadsheetId);

    /** fromTitle のシートを複製して newTitle にする（いちばん右に置く） */
    void duplicateSheet(String spreadsheetId, String fromTitle, String newTitle);

    /** 1つのセルに値か数式を入れる（=DATE(2026,12,1) など） */
    void writeCell(String spreadsheetId, String range, String value);

    /** フォルダを作り、URLを返す */
    String createFolder(String name, String parentFolderId);

    /** ファイルをコピーし、コピーのスプレッドシートURLを返す */
    String copySpreadsheet(String fileId, String name, String folderId);

    /** 本人に共有する（role は writer / reader） */
    void share(String fileId, String email, String role);

    /** 共有を外す */
    void unshare(String fileId, String email);

    /** 別のフォルダへ移す */
    void moveToFolder(String fileId, String folderId);

    /**
     * HTML を Google ドキュメント経由で PDF にして folderId に保存し、PDF の URL を返す（2026/11/30 指輪が追加。給与明細の保存用）。
     * 同じ名前のファイルがあっても上書きせず、もう1つ作る。
     */
    String saveHtmlAsPdf(String name, String html, String folderId);

    /** ログインしている本人の Gmail からメールを送る（2026/11/30 指輪が追加。給与計算のお知らせ用。鍵に gmail.send の許可が要る） */
    void sendMail(String to, String subject, String body);

    /** 仮データで動いているか（画面に表示する） */
    default boolean isFake() { return false; }
}
