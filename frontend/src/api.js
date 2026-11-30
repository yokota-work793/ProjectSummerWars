// 担当：指輪（画面）。Java の API を呼ぶ窓口。画面からは必ずここを通す
// ・ログインは Cookie（セッション）で保つ
// ・安全対策（CSRF）：Java が Cookie「XSRF-TOKEN」に入れた値を、ヘッダー「X-XSRF-TOKEN」で送り返す

function csrfToken() {
  const m = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/)
  return m ? decodeURIComponent(m[1]) : ''
}

/** API のエラー。errors は {入力欄の名前: メッセージ}、status は HTTP の番号 */
export class ApiError extends Error {
  constructor(status, message, errors) {
    super(message)
    this.status = status
    this.errors = errors || {}
  }
}

// いまこの画面がログインしている人。同じブラウザの別タブで別の人がログインすると Cookie が入れ替わるので、ずれたら知らせる
let current = null
const sameUser = (a, b) => a && b && a.username === b.username && a.role === b.role
async function whoAmI() {
  const res = await fetch('/api/me', { credentials: 'same-origin' })
  if (res.status === 401) { window.dispatchEvent(new Event('kintai:logout')); return null }
  const d = safeJson(await res.text())
  return d ? { name: d.username, role: 'ADMIN', roleLabel: '管理', ...d } : null
}
/** ログインしている人が変わっていたら kintai:user-changed を出す。変わっていたら true */
export async function checkUser() {
  const u = await whoAmI().catch(() => null)
  if (u && current && !sameUser(u, current)) {
    current = u
    window.dispatchEvent(new CustomEvent('kintai:user-changed', { detail: u }))
    return true
  }
  if (u) current = u
  return false
}

async function request(method, url, body, isForm = false, retried = false) {
  const headers = { 'X-XSRF-TOKEN': csrfToken() }
  let payload
  if (body !== undefined) {
    if (isForm) {
      headers['Content-Type'] = 'application/x-www-form-urlencoded'
      payload = new URLSearchParams(body)
    } else {
      headers['Content-Type'] = 'application/json'
      payload = JSON.stringify(body)
    }
  }
  const res = await fetch(url, { method, headers, body: payload, credentials: 'same-origin' })
  if (res.status === 401) {
    window.dispatchEvent(new Event('kintai:logout'))
    throw new ApiError(401, 'ログインしてください')
  }
  if (res.status === 403 && !retried) {
    // 1) 別タブで別の人がログインして入れ替わった → 画面をその人に合わせる
    if (await checkUser()) throw new ApiError(403, '同じブラウザの別のタブで別の人がログインしたため、画面をその人に切り替えました。別の人で試すときはシークレットウィンドウを使ってください')
    // 2) 安全対策の値（CSRF）が古かった → 新しい値でもう一度だけ送る
    if (method !== 'GET') return request(method, url, body, isForm, true)
  }
  const text = await res.text()
  const data = text ? safeJson(text) : null
  if (!res.ok) throw new ApiError(res.status, data?.message || `エラーが起きました（${res.status}）`, data?.errors)
  return data
}

function safeJson(text) {
  try { return JSON.parse(text) } catch { return null }
}

export const api = {
  get: (url) => request('GET', url),
  post: (url, body) => request('POST', url, body),
  put: (url, body) => request('PUT', url, body),
  del: (url) => request('DELETE', url),
  login: (username, password) => request('POST', '/api/login', { username, password }, true),
  logout: () => request('POST', '/api/logout'),
  // 役割が届かない（Java が古いまま）ときは、今までどおり「管理」として全部のメニューを出す
  me: () => request('GET', '/api/me').then((d) => (current = { name: d.username, role: 'ADMIN', roleLabel: '管理', ...d })),
}
