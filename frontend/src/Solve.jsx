import { useState } from 'react'

// Code box and Submit button for one problem
export default function Solve({ slug, token }) {
  const [code, setCode] = useState('')
  const [verdict, setVerdict] = useState(null)
  const [busy, setBusy] = useState(false)

  async function submit() {
    setBusy(true)
    const response = await fetch(`/problems/${slug}/submit`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Authorization: `Bearer ${token}`,
      },
      body: JSON.stringify({ code }),
    })
    setVerdict(response.ok
      ? await response.json()
      : { status: 'Submission failed', output: '' })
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
    </div>
  )
}