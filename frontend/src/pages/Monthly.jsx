// 担当：指輪（画面）。給与計算（API：/api/monthly。列の定義は Java の MonthlyColumns＝山川さん）
// 申請・取込状況は monthlyStatus.js、給与計算の流れと仮計算は payroll.js（どちらも仮。実データへの差し替えはそのファイルだけ）
import { useEffect, useMemo, useRef, useState } from 'react'
import { useOutletContext, useSearchParams } from 'react-router-dom'
import { api } from '../api.js'
import { Flash } from '../Layout.jsx'
import { LEVEL, autoYm, mockRows, needsCheck, shiftYm, statusOf } from './monthlyStatus.js'
import { ROLES, ROLE_OF, STAGE_LABEL, STEPS, calcSlips, loadFlow, saveFlow, savePdfs } from './payroll.js'

const label = (ym) => `${Number(ym.slice(0, 4))}年${Number(ym.slice(5))}月`
const yen = (n) => n.toLocaleString('ja-JP')
const hm = (m) => `${Math.floor(m / 60)}:${String(m % 60).padStart(2, '0')}`
const OK_WORDS = ['反映済', '申請なし']
const misses = (s) => [s.attendance, s.expense, s.leave].filter((v) => !OK_WORDS.includes(v) && v !== '未連携').length

/** 年月をカレンダーで選ぶ */
function MonthPicker({ value, onChange }) {
  const [open, setOpen] = useState(false)
  const [year, setYear] = useState(Number(value.slice(0, 4)))
  const ref = useRef(null)
  useEffect(() => { setYear(Number(value.slice(0, 4))) }, [value, open])
  useEffect(() => {
    const close = (e) => { if (ref.current && !ref.current.contains(e.target)) setOpen(false) }
    document.addEventListener('mousedown', close)
    return () => document.removeEventListener('mousedown', close)
  }, [])
  const pick = (ym) => { onChange(ym); setOpen(false) }
  const now = autoYm()
  return (
    <div className="mp" ref={ref}>
      <button className="btn-sub mp-arrow" onClick={() => onChange(shiftYm(value, -1))} title="前の月">◀</button>
      <button className="btn-sub mp-label" onClick={() => setOpen(!open)}>📅 {label(value)}</button>
      <button className="btn-sub mp-arrow" onClick={() => onChange(shiftYm(value, 1))} title="次の月">▶</button>
      {open && (
        <div className="mp-pop">
          <div className="mp-head">
            <button className="link" onClick={() => setYear(year - 1)}>‹</button>
            <strong>{year}年</strong>
            <button className="link" onClick={() => setYear(year + 1)}>›</button>
          </div>
          <div className="mp-grid">
            {Array.from({ length: 12 }, (_, i) => {
              const ym = `${year}-${String(i + 1).padStart(2, '0')}`
              return <button key={ym} className={'mp-m' + (ym === value ? ' on' : '') + (ym === now ? ' now' : '')} onClick={() => pick(ym)}>{i + 1}月</button>
            })}
          </div>
          <button className="link mp-now" onClick={() => pick(now)}>今の集計月（{label(now)}）へ</button>
        </div>
      )}
    </div>
  )
}

/** 明細（報酬明細書と同じ並び） */
function Slip({ item, stage, canCheck, checked, onCheck, onClose, ym }) {
  const { row, status, pay } = item
  const done = stage >= 1
  const v = (n) => (done ? yen(n) : '―')
  const grid = (cells) => <div className="slip-grid">{cells.map(([k, val]) => <div key={k}><small>{k}</small>{val}</div>)}</div>
  const tag = (name, val) => <span className={'tag ' + (LEVEL[val] || 'gray')}>{name} {val}</span>
  return (
    <aside className="drawer">
      <div className="row between no-print">
        <b style={{ fontSize: 18 }}>{row[2]}（{row[1]}）{label(ym)}分</b>
        <span className="row" style={{ gap: 8 }}>
          {done && <button className="btn-sub" onClick={() => window.print()} title="印刷の画面で「PDFに保存」を選ぶと PDF になります">PDFで保存・印刷</button>}
          <button className="btn-sub" onClick={onClose}>閉じる</button>
        </span>
      </div>
      <div className="print-only slip-title"><b>報酬明細書</b><span>{label(ym)}分</span><span>{row[2]}（{row[1]}）様</span></div>
      {misses(status) > 0 && (
        <label className="ck big-ck no-print"><input type="checkbox" checked={checked} disabled={!canCheck} onChange={(e) => onCheck(e.target.checked)} /> 確認しました。このまま計算してOK</label>
      )}
      <div className="row no-print" style={{ marginTop: 8 }}>{tag('勤怠シート', status.attendance)}{tag('交通費・経費', status.expense)}{tag('休暇申請', status.leave)}</div>
      <div className="slip">
        <h3 className="k">勤怠</h3>
        {grid([['出勤日数', `${pay.days}日`], ['総労働', row[9]], ['普通残業', row[10]], ['深夜残業', row[11]], ['土曜出勤', row[12]], ['休日出勤', row[13]], ['有給', `${row[15]}日`], ['特別休暇', `${row[16]}日`]])}
        <h3 className="s">支給</h3>
        {grid([['基本給', v(pay.base)], ...pay.allowances.map(([k, n]) => [k, v(n)]), ['時間外手当', v(pay.ot)], ['インセンティブ', v(pay.incentive)], ['通勤手当（非課税）', v(pay.comm)], ['立替経費', v(pay.exp)], ['課税支給額', v(pay.taxable)], ['非課税支給額', v(pay.nontax)], ['総支給額', v(pay.gross)]])}
        <h3 className="c">控除</h3>
        {grid([['健康保険', v(pay.hi)], ...(pay.ci ? [['介護保険', v(pay.ci)]] : []), ['厚生年金', v(pay.pe)], ['雇用保険', v(pay.ui)], ['支援金', v(pay.sp)], ['社会保険合計', v(pay.soc)], ['課税対象額', v(pay.taxBase)], ['所得税' + (pay.itEstimated ? '（概算）' : ''), v(pay.it)], ['住民税', v(pay.rt)], ['控除合計', v(pay.ded)]])}
      </div>
      {done && pay.notes.length > 0 && <div className="warn no-print" style={{ fontSize: 13 }}><ul style={{ margin: 0, paddingLeft: 18 }}>{pay.notes.map((n) => <li key={n}>{n}</li>)}</ul></div>}
      <div className="net"><span>差引支給額</span><span>{done ? `${yen(pay.net)}円` : '給与計算のあとに出ます'}</span></div>
      <p className="muted no-print" style={{ fontSize: 12 }}>保険料の率と所得税の税額表は「設定」、標準報酬月額・住民税・扶養の数は「社員管理」で変えられます。</p>
    </aside>
  )
}

export default function Monthly() {
  const [params, setParams] = useSearchParams()
  const ym = params.get('ym') || autoYm()
  const [view, setView] = useState(null)
  const [flash, setFlash] = useState({})
  const [savingPdf, setSavingPdf] = useState(false)
  const [useMock, setUseMock] = useState(false)   // 実際のデータで表示（仮データは確認用）
  const { user } = useOutletContext()
  const myRole = ROLE_OF[user.role] || 'admin'          // ログインした人の役割
  const [role, setRole] = useState(myRole)              // 管理の人だけ「確認用」に切り替えられる
  const [flow, setFlow] = useState(() => loadFlow(ym))
  const [q, setQ] = useState('')
  const [filter, setFilter] = useState('all')
  const [open, setOpen] = useState(null)
  const [mails, setMails] = useState([])
  const [backing, setBacking] = useState(false)
  const [why, setWhy] = useState('')

  // 社員の勤怠シートから取り込む（管理だけ）。まだ1人も入っていない月は、開いたときに自動で取り込む
  const [collecting, setCollecting] = useState(false)
  const collect = (auto = false) => {
    setCollecting(true)
    return api.post(`/api/monthly/collect?ym=${ym}`)
      .then((r) => { setFlash(r.errors?.length ? { message: r.message, errors: r.errors } : auto ? {} : { message: r.message }); return api.get(`/api/monthly?ym=${ym}`) })
      .then(setView)
      .catch((e) => setFlash({ error: '勤怠を取り込めません：' + e.message }))
      .finally(() => setCollecting(false))
  }
  useEffect(() => {
    setFlow(loadFlow(ym)); setOpen(null)
    api.get(`/api/monthly?ym=${ym}`).then((v) => {
      setView(v)
      if (user.role === 'ADMIN' && v.rows.length === 0) collect(true)
    }).catch((e) => setFlash({ error: e.message }))
  }, [ym])
  const go = (next) => { setFlash({}); setParams({ ym: next }) }
  const update = (patch) => { const f = { ...flow, ...patch }; setFlow(f); saveFlow(ym, f) }
  // 画面の右下に「送りました」を出し、sr（社労士）・admin（山本さん）には本当にメールを送る
  const mail = (to, text, role) => {
    const id = Date.now() + Math.random()
    setMails((m) => [{ id, to, text }, ...m])
    setTimeout(() => setMails((m) => m.filter((x) => x.id !== id)), 7000)
    if (role) {
      const body = `${text}\n\n勤怠・給与集計：${window.location.origin}/monthly?ym=${ym}`
      api.post('/api/payroll/notify', { to: role, subject: `【勤怠・給与集計】${text}`, body })
        .catch((e) => setFlash({ error: e.message }))
    }
  }

  const baseItems = useMemo(() => {
    if (!view) return []
    return useMock ? mockRows(view.ym) : view.rows.map((row) => ({ row, status: statusOf(row) }))
  }, [view, useMock])
  const [slips, setSlips] = useState(null)
  useEffect(() => {
    if (!view) return
    setSlips(null)
    calcSlips(view.ym, baseItems.map((it) => it.row)).then(setSlips).catch((e) => setFlash({ error: '給与計算ができません：' + e.message }))
  }, [baseItems])
  const items = slips ? baseItems.filter((it) => slips[it.row[1]]).map((it) => ({ ...it, pay: slips[it.row[1]] })) : []

  if (!view || !slips) return <><Flash {...flash} /><p className="muted">読み込み中…</p></>

  const s = flow.stage
  const ok = new Set(flow.ok)
  const open1 = (it) => misses(it.status) > 0 && !ok.has(it.row[1])
  const issues = items.filter(open1).length
  const checked = items.filter((it) => misses(it.status) > 0 && ok.has(it.row[1])).length
  const shown = items.filter((it) => {
    if (filter === 'ng' && !needsCheck(it.status)) return false
    const k = q.trim()
    return !k || it.row[1].includes(k) || it.row[2].includes(k)
  })
  const calcd = s >= 1
  const total = (k) => shown.reduce((a, it) => a + it.pay[k], 0)
  const canCheck = role === 'admin' && s === 0
  const setCheck = (no, on) => { const n = new Set(ok); on ? n.add(no) : n.delete(no); update({ ok: [...n] }) }
  const step = [0, 1, 2, 3, 5][s]

  const next = () => {
    if (s === 0) update({ stage: 1, returned: '' })
    if (s === 1) { update({ stage: 2 }); mail('社労士', `${label(ym)}分の給与明細を確認してください`, 'sr') }
    if (s === 2) { update({ stage: 3 }); mail('山本さん・経理', `${label(ym)}分が承認されました。振込をお願いします`, 'admin') }
    if (s === 3) { update({ stage: 4 }); mail(`各社員（${items.length}人）`, `${label(ym)}分の明細が見られるようになりました（リンク）`) }
  }
  const sendBack = (e) => {
    e.preventDefault()
    const reason = why.trim() || '理由なし'
    update({ stage: 1, returned: reason }); setBacking(false); setWhy('')
    mail('山本さん', `${label(ym)}分が差し戻されました：${reason}`, 'admin')
  }
  const wait = (t) => <div className="pf-wait">{t}</div>

  let action = null
  if (s === 0) action = role === 'admin'
    ? <><button className="btn pf-big" disabled={issues > 0 || items.length === 0} onClick={next}>給与計算する</button>
        <button className="btn-sub" disabled={collecting} onClick={() => collect()}>{collecting ? '取り込んでいます…' : '勤怠を取り込み直す'}</button>
        <span className="muted">{label(ym)}分の勤怠・交通費・休暇を取り込み中です。{issues
          ? <><span className="tag bad">要確認 {issues}人</span> 内容を確認して「このまま計算OK」にチェックを付けると計算できます</>
          : <><span className="tag ok">計算できます</span>{checked ? `（${checked}人は確認済みとして計算）` : ''}</>}</span></>
    : wait('山本さんの給与計算を待っています')
  if (s === 1) action = role === 'admin'
    ? <><button className="btn pf-big" onClick={next}>社労士へ回す</button><button className="btn-sub" onClick={() => update({ stage: 0 })}>計算し直す</button>
        <span className="muted">{flow.returned && <><span className="tag bad">差し戻し：{flow.returned}</span> </>}内容を確認してから回してください。社労士へ自動でメールが届きます</span></>
    : wait('山本さんの確認を待っています（計算済・下書き）')
  if (s === 2) action = role === 'sr'
    ? <><button className="btn pf-big" onClick={next}>承認する</button><button className="btn-danger" onClick={() => setBacking(true)}>差し戻す</button>
        <span className="muted">一覧で金額を見て、気になる人は行を押して明細を確認してください</span></>
    : <>{wait('社労士の承認を待っています')}{role === 'admin' && <button className="btn-sub" onClick={() => update({ stage: 1 })}>回すのを取り消す</button>}</>
  if (s === 3) action = role !== 'sr'
    ? <><button className="btn pf-big" onClick={next}>振込済にする</button>
        <a className="btn-sub" href={`/api/monthly/csv?ym=${ym}`}>振込一覧（CSV）</a>
        <span className="muted">振込の合計 <b>{yen(items.reduce((a, it) => a + it.pay.net, 0))}円</b></span></>
    : wait('承認しました。山本さん・経理の振込を待っています')
  const [saving, setSaving] = [savingPdf, setSavingPdf]
  const savePdf = myRole === 'admin' && !useMock && s >= 3 && (
    <button className="btn-sub" disabled={saving} onClick={() => {
      setSaving(true)
      savePdfs(ym, items.map((it) => it.row))
        .then((r) => setFlash(r.errors.length
          ? { error: `${r.saved.length}人分を保存しました。うまくいかなかったこと：` + r.errors.join('／') }
          : { message: `${r.saved.length}人分の報酬明細書を Drive に保存し、本人に共有しました` + (r.fake ? '（仮データのため実際には保存していません）' : '') }))
        .catch((e) => setFlash({ error: e.message }))
        .finally(() => setSaving(false))
    }}>{saving ? '保存しています…' : '明細を Drive に保存して共有'}</button>)
  if (s === 3 && savePdf) action = <>{action}{savePdf}</>
  if (s === 4) action = <>{wait(`✓ ${label(ym)}分 完了（振込済・明細を配布済み）`)}{savePdf}</>

  const openItem = items.find((it) => it.row[1] === open)

  return (
    <>
      <Flash {...flash} />
      <div className="row between mb">
        <h1>給与計算</h1>
        <MonthPicker value={ym} onChange={go} />
      </div>

      <div className="pf-demo row">
        <b>仮の操作</b>
        <span>表示：{ROLES.find((r) => r.key === role)?.label}</span>
        {myRole === 'admin' && <>
          <span className="muted">確認用にほかの役割で見る</span>
          <select value={role} onChange={(e) => setRole(e.target.value)} style={{ width: 'auto' }}>
            {ROLES.map((r) => <option key={r.key} value={r.key}>{r.label}</option>)}
          </select></>}
        <label className="row" style={{ gap: 6 }}><input type="checkbox" checked={useMock} onChange={(e) => setUseMock(e.target.checked)} style={{ width: 'auto' }} /> 仮データで表示</label>
        {myRole === 'admin' && <button className="link" onClick={() => update({ stage: 0, ok: [], returned: '' })}>この月を最初からやり直す</button>}
        <span className="muted">役割はログインした人で決まります。状態・計算・メールはまだ仮です</span>
      </div>

      {view.fake && <div className="warn">Google につながっていないため、仮データで動いています。</div>}

      <section className="card pf-steps">
        {STEPS.map((t, i) => (
          <div key={t} className={'pf-st' + (i < step ? ' done' : i === step ? ' now' : '')}><i>{i < step ? '✓' : i + 1}</i>{t}</div>
        ))}
      </section>
      <section className="card pad mb row" style={{ marginTop: 12 }} title={STAGE_LABEL[s]}>{action}</section>

      <div className="row mb">
        <input value={q} onChange={(e) => setQ(e.target.value)} placeholder="氏名・社員番号で検索" style={{ maxWidth: 260 }} />
        <select value={filter} onChange={(e) => setFilter(e.target.value)} style={{ width: 'auto' }}>
          <option value="all">すべて表示（{items.length}人）</option>
          <option value="ng">取込に漏れあり（{items.filter((it) => needsCheck(it.status)).length}人・確認済みも含む）</option>
        </select>
        <span className="muted">{shown.length} / {items.length} 人を表示</span>
      </div>

      <div className="card table-wrap">
        <table className="table monthly">
          <thead>
            <tr>
              <th className="stick s1">社員番号</th><th className="stick s2">氏名</th><th>取込</th><th>このまま計算OK</th>
              <th className="n">出勤日数</th><th className="n">総労働</th><th className="n">残業</th>
              <th className="n">総支給額</th><th className="n">控除合計</th><th className="n">差引支給額</th><th>明細</th>
            </tr>
          </thead>
          <tbody>
            {shown.map((it) => {
              const { row, status, pay } = it
              const n = misses(status), ck = ok.has(row[1])
              return (
                <tr key={row[1]} className={'click' + (n && !ck ? ' row-issue' : '')} onClick={(e) => { if (!e.target.closest('.ck')) setOpen(row[1]) }}>
                  <td className="stick s1">{row[1]}</td><td className="stick s2 strong">{row[2]}</td>
                  <td>{status.attendance === '未連携' ? <span className="tag gray">未連携</span> : !n ? <span className="tag ok">OK</span> : ck ? <span className="tag gray">確認済み</span> : <span className="tag bad">漏れ {n}</span>}</td>
                  <td>{n > 0 && <label className="ck"><input type="checkbox" checked={ck} disabled={!canCheck} onChange={(e) => setCheck(row[1], e.target.checked)} /> OK</label>}</td>
                  <td className="n">{pay.days}日</td><td className="n">{row[9]}</td><td className="n">{hm(pay.over + pay.night)}</td>
                  <td className="n">{calcd ? yen(pay.gross) : '―'}</td><td className="n">{calcd ? yen(pay.ded) : '―'}</td>
                  <td className="n strong">{calcd ? yen(pay.net) : '―'}</td>
                  <td><button className="link">見る</button></td>
                </tr>
              )
            })}
            {shown.length === 0 && <tr><td colSpan={11} className="muted">{items.length ? '条件に合う社員はいません。' : 'この月のデータはまだありません。'}</td></tr>}
          </tbody>
          {calcd && shown.length > 0 && (
            <tfoot><tr><td colSpan={7} className="strong">合計（{shown.length}人）＝ 振込の総額</td>
              <td className="n strong">{yen(total('gross'))}</td><td className="n strong">{yen(total('ded'))}</td><td className="n strong">{yen(total('net'))}</td><td /></tr></tfoot>
          )}
        </table>
      </div>
      <p className="muted">行を押すと明細（報酬明細書と同じ並び）が右から開きます。全項目は「振込一覧（CSV）」にも入っています。</p>

      {openItem && <Slip item={openItem} stage={s} ym={ym} canCheck={canCheck} checked={ok.has(open)} onCheck={(on) => setCheck(open, on)} onClose={() => setOpen(null)} />}

      {backing && (
        <div className="pf-modal" onClick={(e) => { if (e.target === e.currentTarget) setBacking(false) }}>
          <form className="card pad" onSubmit={sendBack}>
            <b>差し戻しの理由</b>
            <textarea rows={3} value={why} onChange={(e) => setWhy(e.target.value)} placeholder="例：鈴木さんの交通費の申請が漏れています" style={{ width: '100%', margin: '10px 0', font: 'inherit', fontSize: 16, padding: 8 }} />
            <div className="row"><button className="btn-danger">差し戻す</button><button type="button" className="btn-sub" onClick={() => setBacking(false)}>やめる</button></div>
          </form>
        </div>
      )}

      <div className="pf-mails">{mails.map((m) => <div key={m.id}><b>✉ 自動メール → {m.to}</b><br />{m.text}</div>)}</div>
    </>
  )
}
