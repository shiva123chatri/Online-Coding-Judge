import { useEffect, useState } from 'react'
import Solve from './Solve.jsx'
import AddProblem from './AddProblem.jsx'

// Reads the role from the token. The backend still does the real check.
function getRole(token) {
  const middle = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
  return JSON.parse(atob(middle)).role
}

export default function Problems({ token, onLogout }) {
  const [problems, setProblems] = useState([])
  const [solved, setSolved] = useState([])       // slugs the user has solved
  const [selected, setSelected] = useState(null) // the open problem
  const [adding, setAdding] = useState(false)    // is the admin form open?
  const [search, setSearch] = useState('')
  const [level, setLevel] = useState('All')
  const [error, setError] = useState('')

  // Reloads whenever the user returns to the list
  useEffect(() => {
    async function load() {
      const auth = { headers: { Authorization: `Bearer ${token}` } }
      const response = await fetch('/problems', auth)

      if (response.status === 401) return onLogout()
      if (!response.ok) return setError('Could not load problems. Refresh to try again.')

      const list = await response.json()
      setProblems(list)

      // A problem is solved if any attempt at it was accepted
      const results = await Promise.all(list.map(async (p) => {
        const res = await fetch(`/problems/${p.slug}/submissions`, auth)
        const attempts = res.ok ? await res.json() : []
        return attempts.some((a) => a.status === 'Accepted') ? p.slug : null
      }))
      setSolved(results.filter(Boolean))
    }
    load()
  }, [token, adding, selected])

  if (adding) {
    return <AddProblem token={token} onDone={() => setAdding(false)} />
  }

  if (selected) {
    return (
      <main className="solve">
        <button onClick={() => setSelected(null)}>Back to problems</button>
        <div className="split">
          <section>
            <h2>{selected.title}</h2>
            <span className={selected.difficulty}>{selected.difficulty}</span>
            <p>{selected.statement}</p>
            <h3>Sample input</h3>
            <pre>{selected.sampleInput}</pre>
            <h3>Sample output</h3>
            <pre>{selected.sampleOutput}</pre>
          </section>
          <section>
            {/* key gives each problem a fresh editor */}
            <Solve key={selected.slug} slug={selected.slug} token={token} />
          </section>
        </div>
      </main>
    )
  }

  const visible = problems.filter((p) =>
    (level === 'All' || p.difficulty === level) &&
    p.title.toLowerCase().includes(search.toLowerCase()))
  const done = problems.filter((p) => solved.includes(p.slug)).length
  const percent = problems.length ? (done / problems.length) * 100 : 0

  return (
    <main>
      <div className="bar">
        <h2>Problem sheet</h2>
        <div>
          {getRole(token) === 'ADMIN' && <button onClick={() => setAdding(true)}>Add problem</button>}{' '}
          <button onClick={onLogout}>Log out</button>
        </div>
      </div>

      <p>{done} of {problems.length} solved</p>
      <div className="progress"><div style={{ width: `${percent}%` }} /></div>

      <div className="filters">
        <input placeholder="Search problems" value={search} onChange={(e) => setSearch(e.target.value)} />
        <select value={level} onChange={(e) => setLevel(e.target.value)}>
          {['All', 'Easy', 'Medium', 'Hard'].map((l) => <option key={l}>{l}</option>)}
        </select>
      </div>

      <p>{error}</p>
      <table>
        <thead>
          <tr><th>Status</th><th>Problem</th><th>Difficulty</th></tr>
        </thead>
        <tbody>
          {visible.map((p) => (
            <tr key={p.id}>
              <td className="Easy">{solved.includes(p.slug) ? '✓ Solved' : ''}</td>
              <td><button className="title" onClick={() => setSelected(p)}>{p.title}</button></td>
              <td className={p.difficulty}>{p.difficulty}</td>
            </tr>
          ))}
        </tbody>
      </table>
      {visible.length === 0 && <p>No problems match. Change the search or difficulty.</p>}
    </main>
  )
}