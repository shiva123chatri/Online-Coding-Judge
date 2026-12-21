import { useEffect, useState } from 'react'

export default function Solve({ slug, token }) {
  const [code, setCode] = useState('')
  const [verdict, setVerdict] = useState(null)
  const [history, setHistory] = useState([])
  const [busy, setBusy] = useState(false)
  const auth = { Authorization: `Bearer ${token}` }

  // Fetches past attempts
  async function loadHistory() {
    const response = await fetch(`/problems/${slug}/submissions`, { headers: auth })
    if (response.ok) setHistory(await response.json())
  }

  useEffect(() => { loadHistory() }, [slug])

  async function submit() {
    setBusy(true)
    const response = await fetch(`/problems/${slug}/submit`, {
      method: 'POST',
      headers: { ...auth, 'Content-Type': 'application/json' },
      body: JSON.stringify({ code }),
    })
    setVerdict(response.ok
      ? await response.json()
      : { status: 'Submission failed', output: '' })
    await loadHistory()
    setBusy(false)
  }

  return (
    <div>
      <h3>Your Python code</h3>
      <textarea rows="10" cols="60" value={code} onChange={(e) => setCode(e.target.value)} />
      <p><button onClick={submit} disabled={busy}>{busy ? 'Running...' : 'Submit'}</button></p>
      {verdict && (
        <>
          <h3>{verdict.status}</h3>
          <pre>{verdict.output}</pre>
        </>
      )}

      <h3>My submissions</h3>
      {history.map((item) => (
        <p key={item.id}>
          {new Date(item.createdAt).toLocaleString()}: {item.status}{' '}
          <button onClick={() => setCode(item.code)}>Load code</button>
        </p>
      ))}
    </div>
  )
}