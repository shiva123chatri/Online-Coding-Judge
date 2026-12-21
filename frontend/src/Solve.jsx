import { useEffect, useState } from 'react'
import Editor from '@monaco-editor/react'

// Code shown in the editor before the user types anything
const STARTER = {
  python: '# Write your solution here\n',
  cpp: '#include <iostream>\nusing namespace std;\n\nint main() {\n    \n    return 0;\n}\n',
  java: 'public class Main {\n    public static void main(String[] args) {\n        \n    }\n}\n',
}

export default function Solve({ slug, token }) {
  const [language, setLanguage] = useState('python')
  const [drafts, setDrafts] = useState(STARTER) // one draft per language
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
      body: JSON.stringify({ language, code: drafts[language] }),
    })

    if (!response.ok) {
            const reason = response.status === 429
        ? 'Too many submissions. Wait a minute.'
        : 'Submission failed'
      setVerdict({ status: reason, output: '' })
      setBusy(false)
      return
    }

    // Check every second until the worker has finished
    let result = await response.json()
    while (result.status === 'Queued' || result.status === 'Running') {
      setVerdict(result)
      await new Promise((resolve) => setTimeout(resolve, 1000))
      const check = await fetch(`/submissions/${result.id}`, { headers: auth })
      if (!check.ok) break
      result = await check.json()
    }

    setVerdict(result)
    await loadHistory()
    setBusy(false)
  }

  // Puts an old attempt back in the editor
  function load(item) {
    const itemLanguage = item.language || 'python'
    setLanguage(itemLanguage)
    setDrafts({ ...drafts, [itemLanguage]: item.code })
  }

  return (
    <div>
      <h3>Your code</h3>
      <p>
        <select value={language} onChange={(e) => setLanguage(e.target.value)}>
          <option value="python">Python</option>
          <option value="cpp">C++</option>
          <option value="java">Java</option>
        </select>
      </p>

      <div style={{ textAlign: 'left' }}>
        <Editor
          height="350px"
          theme="vs-dark"
          language={language}
          value={drafts[language]}
          onChange={(value) => setDrafts({ ...drafts, [language]: value ?? '' })}
          options={{ minimap: { enabled: false }, fontSize: 14 }}
        />
      </div>

      <p><button onClick={submit} disabled={busy}>{busy ? 'Running...' : 'Submit'}</button></p>
      {verdict && (
        <>
          <h3 style={{ color: verdict.status === 'Accepted' ? '#22c55e' : '#f87171' }}>
            {verdict.status}
          </h3>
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