import { useEffect, useState } from 'react'

export default function Solve({ slug, token }) {
  const [language, setLanguage] = useState('python')
  const [code, setCode] = useState('')
  const [verdict, setVerdict] = useState(null)
  const [history, setHistory] = useState([])
  const [busy, setBusy] = useState(false)
  const auth = { Authorization: `Bearer ${token}` }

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
      body: JSON.stringify({ language, code }),
    })
    setVerdict(response.ok
      ? await response.json()
      : { status: 'Submission failed', output: '' })
    await loadHistory()
    setBusy(false)
  }

  // Puts an old attempt back in the editor
  function load(item) {
    setLanguage(item.language || 'python')
    setCode(item.code)
  }

  return (
    <div>
      <h3>Your code</h3>
      <p>
        <select value={language} onChange={(e) => setLanguage(e.target.value)}>
          <option value="python">Python</option>
          <option value="cpp">C++</option>
          <option value="java">Java (class must be Main)</option>
        </select>
      </p>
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
          {new Date(item.createdAt).toLocaleString()}: {item.language || 'python'}, {item.status}{' '}
          <button onClick={() => load(item)}>Load code</button>
        </p>
      ))}
    </div>
  )
}