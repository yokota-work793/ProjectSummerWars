import { api } from '../api.js'
// 担当：指輪（画面）。給与計算の流れと、明細の仮計算
// 計算は Java（POST /api/payroll/calc）。月の状態（stage）と確認済みの社員は、まだブラウザに保存する仮の仕組み

export const STEPS = ['取込', '給与計算', '社労士の承認', '振込', '配布']
/** 月の状態：0=取込中 1=計算済（下書き） 2=承認待ち 3=承認済 4=振込済・配布済 */
export const STAGE_LABEL = ['取込中', '計算済（下書き）', '社労士の承認待ち', '承認済（振込待ち）', '振込済・配布済']

/** 画面の中の役割（ログインした人の役割から決まる。管理の人は確認用に切り替えられる） */
export const ROLES = [
  { key: 'admin', label: '山本さん（管理）' },
  { key: 'sr', label: '社労士' },
  { key: 'acc', label: '経理' },
]
/** Java の役割（/api/me の role）→ 画面の中の役割 */
export const ROLE_OF = { ADMIN: 'admin', SR: 'sr', ACCOUNTING: 'acc' }

const KEY = (ym) => `kintai:payflow:${ym}`
export function loadFlow(ym) {
  try { return { stage: 0, ok: [], returned: '', ...JSON.parse(localStorage.getItem(KEY(ym)) || '{}') } }
  catch { return { stage: 0, ok: [], returned: '' } }
}
export function saveFlow(ym, flow) {
  try { localStorage.setItem(KEY(ym), JSON.stringify(flow)) } catch { /* 保存できなくても画面は動く */ }
}

const min = (t) => { const [h, m] = String(t || '0:00').split(':').map(Number); return (h || 0) * 60 + (m || 0) }

/**
 * 給与計算（Java の payroll/PayrollCalculator が計算する。率・税額表は画面「設定」、標準報酬月額・住民税・扶養は社員管理）
 * rows は月次集計の行（MonthlyColumns の並び）。返り値は {社員番号: 明細}
 */
export async function calcSlips(ym, rows) {
  const res = await api.post('/api/payroll/calc', { ym, rows })
  const out = {}
  for (const row of rows) {
    const s = res[row[1]]
    if (!s) continue
    out[row[1]] = { ...s, days: Number(row[8]) || 0, over: min(row[10]), night: min(row[11]),
      allowances: s.allowances.map((a) => [a.name, a.amount]) }
  }
  return out
}

/** 明細を PDF にして Drive に保存する（管理だけ）。{saved:[{no,name,url}], errors, fake} */
export function savePdfs(ym, rows) {
  return api.post('/api/payroll/pdf', { ym, rows })
}
