// 担当：指輪（画面）。ログインする人の登録・ユーザー名とパスワードの変更（API：/api/users。「管理」の人だけ）。画面「設定」の中に出す
import { useEffect, useState } from 'react'
import { api } from '../api.js'
import { Flash } from '../Layout.jsx'

export const ROLE_LABEL = { ADMIN: '管理', SR: '社労士', ACCOUNTING: '経理' }
const ROLE_NOTE = {
  ADMIN: '社員管理・給与計算・設定・この画面。全部できる',
  SR: '給与計算だけ見られる。承認・差し戻し',
  ACCOUNTING: '給与計算だけ見られる。振込済にする',
}
const EMPTY = { username: '', name: '', role: 'SR', password: '' }

export default function Users({ me, embedded = false }) {
  const [list, setList] = useState(null)
  const [flash, setFlash] = useState({})
  const [form, setForm] = useState(EMPTY)
  const [errs, setErrs] = useState({})
  const [busy, setBusy] = useState(false)

  const load = () => api.get('/api/users').then(setList).catch((e) => setFlash({ error: e.message }))
  useEffect(() => { load() }, [])

  const run = async (fn) => {
    setBusy(true); setFlash({}); setErrs({})
    try { const r = await fn(); setFlash({ message: r.message }); await load(); return true }
    catch (ex) { setFlash({ error: ex.message }); setErrs(ex.errors || {}); return false }
    finally { setBusy(false) }
  }
  const add = async (e) => {
    e.preventDefault()
    if (await run(() => api.post('/api/users', form))) setForm(EMPTY)
  }
  const change = (u, patch) => run(() => api.put(`/api/users/${u.id}`, patch))
  const resetPw = (u) => {
    const pw = prompt(`${u.name}さんの新しいパスワード（4文字以上）`)
    if (pw) change(u, { password: pw })
  }
  const rename = async (u) => {
    const n = prompt(`${u.name}さんの新しいユーザー名（半角英数字3文字以上）`, u.username)
    if (!n || n === u.username) return
    const ok = await change(u, { username: n })
    if (ok && u.username === me.username) {   // 自分のユーザー名を変えたら入り直す
      alert('自分のユーザー名を変えたので、新しいユーザー名でログインし直してください。')
      await api.logout().catch(() => {}); window.location.href = '/login'
    }
  }
  const remove = (u) => { if (confirm(`${u.name}さんを削除します。よろしいですか？`)) run(() => api.del(`/api/users/${u.id}`)) }

  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })
  const err = (k) => errs[k] && <small className="field-error">{errs[k]}</small>

  return (
    <>
      <Flash {...flash} />
      {embedded ? <h2 className="section">ログインする人（ユーザー名・パスワード）</h2> : <h1>ログインする人</h1>}
      <p className="muted lead">管理画面に入れる人を登録し、ユーザー名とパスワードを変えます。役割で見られる画面が変わります。最初は yamamoto（管理）・syaroushi（社労士）・keiri（経理）、パスワードはすべて 1111 です。</p>

      <section className="card pad mb">
        <h2>新しく登録する</h2>
        <form onSubmit={add}>
          <div className="grid">
            <label>ユーザー名（半角英数字）<input value={form.username} onChange={set('username')} placeholder="例：tanaka" required minLength={3} />{err('username')}</label>
            <label>名前<input value={form.name} onChange={set('name')} placeholder="例：社労士 花子" required />{err('name')}</label>
            <label>役割
              <select value={form.role} onChange={set('role')}>
                {Object.keys(ROLE_LABEL).map((k) => <option key={k} value={k}>{ROLE_LABEL[k]}</option>)}
              </select>
              <small>{ROLE_NOTE[form.role]}</small>{err('role')}
            </label>
            <label>最初のパスワード（4文字以上）<input type="text" value={form.password} onChange={set('password')} required minLength={4} />
              <small>本人に伝えて、ログイン後に「パスワード変更」で変えてもらいます</small>{err('password')}</label>
          </div>
          <button className="btn" disabled={busy}>登録する</button>
        </form>
      </section>

      <section className="card">
        <div className="table-wrap">
          <table className="table">
            <thead><tr><th>名前</th><th>ユーザー名</th><th>役割</th><th>状態</th><th></th></tr></thead>
            <tbody>
              {list === null && <tr><td colSpan={5} className="muted">読み込み中…</td></tr>}
              {list?.length === 0 && <tr><td colSpan={5} className="muted">まだだれも登録されていません（いまは初期の管理者 {me.username} で入っています）</td></tr>}
              {list?.map((u) => (
                <tr key={u.id}>
                  <td>{u.name}</td>
                  <td>{u.username}</td>
                  <td>
                    <select value={u.role} disabled={busy} onChange={(e) => change(u, { role: e.target.value })} style={{ width: 'auto' }}>
                      {Object.keys(ROLE_LABEL).map((k) => <option key={k} value={k}>{ROLE_LABEL[k]}</option>)}
                    </select>
                  </td>
                  <td>{u.enabled ? <span className="tag ok">使える</span> : <span className="tag gray">止めている</span>}</td>
                  <td className="row" style={{ gap: 8 }}>
                    <button className="link" disabled={busy} onClick={() => change(u, { enabled: !u.enabled })}>{u.enabled ? '止める' : '使えるようにする'}</button>
                    <button className="link" disabled={busy} onClick={() => rename(u)}>ユーザー名変更</button>
                    <button className="link" disabled={busy} onClick={() => resetPw(u)}>パスワード変更</button>
                    {u.username !== me.username && <button className="link" disabled={busy} onClick={() => remove(u)}>削除</button>}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
    </>
  )
}
