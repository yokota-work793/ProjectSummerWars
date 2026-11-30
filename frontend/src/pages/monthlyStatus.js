// 担当：指輪（画面）。月次集計の「申請・取込状況」
// 月次集計の行から状況を判断する。仮データ（モック）は 2026/11/30 に削除。もっと細かくするときは、Java の API（/api/monthly）が社員ごとの
// { attendance, expense, leave } を返すようにして、statusOf をその値を返すだけに差し替える。

/** 状態の種類と色（ok＝緑、warn＝黄、bad＝赤、gray＝灰） */
export const LEVEL = {
  反映済: 'ok', 申請なし: 'ok',
  未反映: 'warn', 承認待ち: 'warn', 未確認: 'warn',
  記入漏れ: 'bad', 未申請: 'bad',
  未連携: 'gray',
}
export const needsCheck = (s) => ['warn', 'bad'].includes(LEVEL[s.attendance]) || ['warn', 'bad'].includes(LEVEL[s.expense]) || ['warn', 'bad'].includes(LEVEL[s.leave])

/** 絞り込みの種類 */
export const FILTERS = [
  { key: 'all', label: 'すべて表示' },
  { key: 'issue', label: '申請漏れ・未反映あり（要確認）', test: needsCheck },
  { key: 'attendance', label: '勤怠未反映', test: (s) => LEVEL[s.attendance] !== 'ok' && s.attendance !== '未連携' },
  { key: 'expense', label: '交通費・経費 未申請/未反映', test: (s) => ['warn', 'bad'].includes(LEVEL[s.expense]) },
  { key: 'leave', label: '休暇申請 未申請/未反映', test: (s) => ['warn', 'bad'].includes(LEVEL[s.leave]) },
]

/** 実データの行の状態（まだ連携していないので「未連携」） */
export function statusOf() {
  return { attendance: '未連携', expense: '未連携', leave: '未連携' }
}


/** カレンダーから集計する年月を決める：1〜15日は前月、16日以降は当月 */
export function autoYm(today = new Date()) {
  const d = new Date(today.getFullYear(), today.getMonth() - (today.getDate() <= 15 ? 1 : 0), 1)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
}
export function shiftYm(ym, n) {
  const [y, m] = ym.split('-').map(Number)
  const d = new Date(y, m - 1 + n, 1)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
}
