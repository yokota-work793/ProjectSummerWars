// 担当：指輪（画面）。設定（API：/api/settings）
import { useEffect, useState } from 'react'
import { useOutletContext } from 'react-router-dom'
import Users from './Users.jsx'
import { api } from '../api.js'
import { Flash } from '../Layout.jsx'

export default function Settings() {
  const { user } = useOutletContext()
  const [v, setV] = useState(null)
  const [flash, setFlash] = useState({})
  const [sheetUrl, setSheetUrl] = useState('')
  const [busy, setBusy] = useState(false)

  useEffect(() => { api.get('/api/settings').then(setV).catch((e) => setFlash({ error: e.message })) }, [])
  if (!v) return <><Flash {...flash} /><p className="muted">読み込み中…</p></>

  const field = (key, label, note, type = 'text') => (
    <label>{label}<input type={type} value={v[key] || ''} onChange={(e) => setV({ ...v, [key]: e.target.value })} />{note && <small>{note}</small>}</label>
  )

  const save = async (e) => {
    e.preventDefault()
    setBusy(true); setFlash({})
    try { const r = await api.put('/api/settings', v); setFlash({ message: r.message, errors: r.errors }) }
    catch (ex) { setFlash({ error: ex.message }) }
    finally { setBusy(false); window.scrollTo(0, 0) }
  }

  const importGas = async (e) => {
    e.preventDefault()
    if (!confirm('GAS 版の社員管理表から社員を取り込みます。すでにいる社員番号は飛ばします。よろしいですか？')) return
    setBusy(true); setFlash({})
    try { const r = await api.post('/api/settings/import', { sheetUrl }); setFlash({ message: r.message }) }
    catch (ex) { setFlash({ error: ex.message }) }
    finally { setBusy(false); window.scrollTo(0, 0) }
  }

  return (
    <>
      <Flash {...flash} />
      <h1>設定</h1>
      <p className="muted lead">Google のファイルは、サービスアカウント（README 参照）に「編集者」で共有してからURLを貼ってください。既存のフォーム・スプレッドシートも、そのまま使えます。</p>
      <form onSubmit={save}>
        <h2 className="section">勤怠シート</h2>
        <div className="card pad grid">
          {field('TEMPLATE_SHEET_URL', '勤怠表のひな型（スプレッドシートURL）', '新しい社員の勤怠シートは、これをコピーして作ります。「テンプレ」シートが必要です')}
          {field('ROOT_FOLDER_URL', '社員フォルダを作る場所（フォルダURL）')}
          {field('RETIRED_FOLDER_URL', '退職者フォルダ（フォルダURL・任意）', '削除した社員のフォルダを移します')}
        </div>
        <h2 className="section">交通費・経費フォーム</h2>
        <div className="card pad grid">
          {field('FORM_TRANSPORT_URL', '交通費フォーム（社員に配るURL）')}
          {field('FORM_TRANSPORT_SHEET_URL', '交通費フォームの回答シート（スプレッドシートURL）')}
          {field('FORM_EXPENSE_URL', '経費フォーム（社員に配るURL）')}
          {field('FORM_EXPENSE_SHEET_URL', '経費フォームの回答シート（スプレッドシートURL）')}
        </div>
        <p className="muted">回答シートには「社員番号」「利用日（日付）」「金額」の質問の列と、山本さんがチェックする「承認」列が必要です（承認の列はシートに自分で足します）。</p>
        <h2 className="section">社労士</h2>
        <div className="card pad grid">
          {field('MAIL_TO', '社労士のメールアドレス', '明細および月次集計のCSVを送る先。試しの間は sashiwa0713naoto@gmail.com、本番は社労士本人のアドレスに変える', 'email')}
          {field('MAIL_ADMIN', '山本さん（管理）のメールアドレス', '承認・差し戻しのお知らせを送る先。試しの間は sashiwa0713naoto@gmail.com、本番は山本さん本人のアドレスに変える', 'email')}
        </div>
        <h2 className="section">給与計算の率（本人負担分・‰＝千分率。空なら既定値）</h2>
        <div className="card pad grid">
          {field('PAY_COMPANY_NAME', '明細に載せる会社名', '空なら「株式会社SyeeD」')}
          {field('PAY_PDF_FOLDER', '明細の保存先フォルダ（Google Drive の URL）', '給与計算の「明細を Drive に保存」で、報酬明細書の PDF をここに入れます。サービスアカウントを編集者で共有しておくこと')}
          {field('PAY_HEALTH_PERMIL', '健康保険（‰）', '既定 48.35（＝4.835%）。協会けんぽの都道府県の料率の半分')}
          {field('PAY_CARE_PERMIL', '介護保険（‰）', '既定 7.95。40〜64歳の人だけ')}
          {field('PAY_PENSION_PERMIL', '厚生年金（‰）', '既定 91.5（＝9.15%）')}
          {field('PAY_EMPLOYMENT_PERMIL', '雇用保険（‰）', '既定 5（＝0.5%）。総支給（通勤手当を含む）にかける')}
          {field('PAY_SUPPORT_PERMIL', '子ども・子育て支援金（‰）', '既定 1.15')}
          {field('PAY_MONTHLY_HOURS', '月平均所定労働時間（時間）', '既定 160。残業単価＝（基本給＋手当）÷この時間')}
          {field('PAY_PAY_MONTH_OFFSET', '給与の支払月（1＝翌月払い、0＝当月払い）', '既定 1。所得税はこの支払月の年の税額表で引く（2027年1月支払いから令和9年分）')}
          {field('PAY_OVERTIME_FLOOR_HOUR', '残業の1時間未満を切り捨てる（1＝する、0＝しない）', '既定 1（9月の明細は残業30分で時間外手当0円）')}
        </div>
        <h2 className="section">所得税の税額表（月額表・甲欄）：ふだんは空でよい</h2>
        <div className="card pad">
          <label>国税庁の「給与所得の源泉徴収税額表（月額表）」の Excel から、「以上」「未満」「扶養0人〜7人」の列を全行コピーして貼り付けます
            <textarea rows={8} value={v.PAY_TAX_TABLE || ''} onChange={(e) => setV({ ...v, PAY_TAX_TABLE: e.target.value })} placeholder={'105,000\t107,000\t170\t0\t0 …'} style={{ fontFamily: 'monospace' }} />
            <small>空のときは、国税庁の令和8年分・令和9年分の月額表（システムに入っています）を支払う年で自動で使います。ここに貼ると、貼った表を優先します</small></label>
        </div>
        <div style={{ marginTop: 18 }}><button className="btn" disabled={busy}>保存</button></div>
      </form>

      <div style={{ marginTop: 32 }}><Users me={user} embedded /></div>
    </>
  )
}
