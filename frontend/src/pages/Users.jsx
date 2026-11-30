// 担当：指輪（画面）。ログインする人の登録（API：/api/users。「管理」の人だけ）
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

export default function Users({ me }) {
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
    const pw = prompt(`${u.name}さんの新しいパスワード（8文字以上）`)
    if (pw) change(u, { password: pw })
  }
  const remove = (u) => { if (confirm(`${u.name}さんを削除します。よろしいですか？`)) run(() => api.del(`/api/users/${u.id}`)) }

  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })
  const err = (k) => errs[k] && <small className="field-error">{errs[k]}</small>

  return (
    <>
      <Flash {...flash} />
      <h1>ログインする人</h1>
      <p className="muted lead">管理画面に入れる人（社労士・山本さん・経理など）を登録します。ユーザー名はメールアドレスです。役割で見られる画面が変わります。</p>

      <section className="card pad mb">
        <h2>新しく登録する</h2>
        <form onSubmit={add}>
          <div className="grid">
            <label>メールアドレス（ユーザー名）<input type="email" value={form.username} onChange={set('username')} required />{err('username')}</label>
            <label>名前<input value={form.name} onChange={set('name')} placeholder="例：社労士 花子" required />{err('name')}</label>
            <label>役割
              <select value={form.role} onChange={set('role')}>
                {Object.keys(ROLE_LABEL).map((k) => <option key={k} value={k}>{ROLE_LABEL[k]}</option>)}
              </select>
              <small>{ROLE_NOTE[form.role]}</small>{err('role')}
            </label>
            <label>最初のパスワード（8文字以上）<input type="text" value={form.password} onChange={set('password')} required minLength={8} />
              <small>本人に伝えて、ログイン後に「パスワード変更」で変えてもらいます</small>{err('password')}</label>
          </div>
          <button className="btn" disabled={busy}>登録する</button>
        </form>
      </section>

      <section className="card">
        <div className="table-wrap">
          <table className="table">
            <thead><tr><th>名前</th><th>メールアドレス</th><th>役割</th><th>状態</th><th></th></tr></thead>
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
                    <button className="link" disabled={busy} onClick={() => resetPw(u)}>パスワード再設定</button>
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
