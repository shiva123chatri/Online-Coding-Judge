import { useState } from 'react'

const FIELDS = ['slug', 'title', 'difficulty', 'statement', 'sampleInput', 'sampleOutput']

export default function AddProblem({ token, onDone }) {
  const [form, setForm] = useState({ difficulty: 'Easy' })
  const [tests, setTests] = useState([{ input: '', output: '' }])
  const [message, setMessage] = useState('')

  function changeTest(index, key, value) {
    setTests(tests.map((t, i) => (i === index ? { ...t, [key]: value } : t)))
  }

  async function save() {
    const response = await fetch('/problems', {
      method: 'POST',
      headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' },
      body: JSON.stringify({ ...form, tests }),
    })
    if (response.ok) onDone()
    else setMessage(`Could not save (error ${response.status}). Fill in every field.`)
  }

  return (
    <main>
      <button onClick={onDone}>Back</button>
      <h2>Add problem</h2>

      {FIELDS.map((field) => (
        <p key={field}>
          <textarea
            rows={field === 'statement' ? 4 : 1}
            cols="50"
            placeholder={field === 'slug' ? 'slug (e.g. max-of-three)' : field}
            value={form[field] || ''}
            onChange={(e) => setForm({ ...form, [field]: e.target.value })}
          />
        </p>
      ))}

      <h3>Hidden tests</h3>
      {tests.map((test, i) => (
        <p key={i}>
          <textarea placeholder="input" value={test.input}
            onChange={(e) => changeTest(i, 'input', e.target.value)} />
          <textarea placeholder="expected output" value={test.output}
            onChange={(e) => changeTest(i, 'output', e.target.value)} />
        </p>
      ))}

      <button onClick={() => setTests([...tests, { input: '', output: '' }])}>Add test</button>
      {' '}<button onClick={save}>Save problem</button>
      <p>{message}</p>
    </main>
  )
}