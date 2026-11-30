// 担当：指輪（画面）。自分のパスワードを変える（API：PUT /api/me/password）
import { useState } from 'react'
import { api } from '../api.js'
import { Flash } from '../Layout.jsx'

export default function Password() {
  const [v, setV] = useState({ current: '', next: '', again: '' })
  const [flash, setFlash] = useState({})
  const [busy, setBusy] = useState(false)
  const set = (k) => (e) => setV({ ...v, [k]: e.target.value })

  const save = async (e) => {
    e.preventDefault()
    if (v.next !== v.again) { setFlash({ error: '新しいパスワードが2回とも同じになっていません' }); return }
    setBusy(true); setFlash({})
    try { const r = await api.put('/api/me/password', { current: v.current, next: v.next }); setFlash({ message: r.message }); setV({ current: '', next: '', again: '' }) }
    catch (ex) { setFlash({ error: ex.message }) }
    finally { setBusy(false) }
  }

  return (
    <>
      <Flash {...flash} />
      <h1>パスワード変更</h1>
      <form className="card pad" onSubmit={save} style={{ maxWidth: 420 }}>
        <label>いまのパスワード<input type="password" value={v.current} onChange={set('current')} required /></label>
        <label>新しいパスワード（4文字以上）<input type="password" value={v.next} onChange={set('next')} required minLength={4} /></label>
        <label>新しいパスワード（もう一度）<input type="password" value={v.again} onChange={set('again')} required minLength={4} /></label>
        <button className="btn" disabled={busy}>変える</button>
      </form>
    </>
  )
}
