// 担当：指輪（画面）。給与計算の流れと、明細の仮計算
// いまは画面だけで動く仮の仕組み（ブラウザに保存）。本番では Java の API が
// 「月の状態（stage）」「確認済みの社員」「計算結果」を返すようにして、ここを API 呼び出しに差し替える。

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

const num = (v) => Number(String(v || '0').replace(/,/g, '')) || 0
const min = (t) => { const [h, m] = String(t || '0:00').split(':').map(Number); return (h || 0) * 60 + (m || 0) }

/**
 * 仮の給与計算（率はすべて仮。本番は設定の料率・税額表を使う）
 * row は MonthlyColumns と同じ並び：6=基本給 8=出勤日数 9=総労働 10=残業 11=深夜 17=通勤 18=住宅 19=固定手当 20=固定手当名 23=交通費精算 24=経費精算
 */
export function calcPay(row) {
  const base = num(row[6]), days = num(row[8]), over = min(row[10]), night = min(row[11])
  const comm = num(row[17]), house = num(row[18]), fixed = num(row[19])
  const exp = num(row[23]) + num(row[24])
  const hourly = base / 160
  const ot = Math.round(hourly * 1.25 * over / 60 + hourly * 0.25 * night / 60)
  const allowances = [['住宅手当', house], [row[20] || '固定手当', fixed]].filter(([, v]) => v > 0)
  const taxable = days ? base + house + fixed + ot : 0
  const gross = taxable + (days ? comm : 0) + exp
  const hi = Math.round(taxable * 0.05), pe = Math.round(taxable * 0.0915), ui = Math.round(gross * 0.0055), sp = Math.round(taxable * 0.0012)
  const soc = hi + pe + ui + sp
  const it = Math.max(0, Math.round((taxable - soc - 88000) * 0.05)), rt = days ? 9000 : 0
  const ded = soc + it + rt
  return { base, days, over, night, comm, exp, ot, allowances, taxable, gross, hi, pe, ui, sp, soc, it, rt, ded, net: gross - ded }
}
