import { useEffect, useState } from 'react'
import Solve from './Solve.jsx'

export default function Problems({ token, onLogout }) {
  const [problems, setProblems] = useState([])
  const [selected, setSelected] = useState(null) // the problem being viewed
  const [error, setError] = useState('')

  // Load the list once, when this screen opens
  useEffect(() => {
    async function load() {
      const response = await fetch('/problems', {
        headers: { Authorization: `Bearer ${token}` },
      })

      if (response.status === 401) {
        onLogout() // the token has expired
      } else if (response.ok) {
        setProblems(await response.json())
      } else {
        setError('Could not load problems.')
      }
    }
    load()
  }, [token])

  // One problem, with the code box
  if (selected) {
    return (
      <main>
        <button onClick={() => setSelected(null)}>Back</button>
        <h2>{selected.title} ({selected.difficulty})</h2>
        <p>{selected.statement}</p>
        <h3>Sample input</h3>
        <pre>{selected.sampleInput}</pre>
        <h3>Sample output</h3>
        <pre>{selected.sampleOutput}</pre>
        <Solve slug={selected.slug} token={token} />
      </main>
    )
  }

  // The list of problems
  return (
    <main>
      <h2>Problems</h2>
      <p>{error}</p>
      {problems.map((problem) => (
        <p key={problem.id}>
          <button onClick={() => setSelected(problem)}>{problem.title}</button>
          {' '}{problem.difficulty}
        </p>
      ))}
      <button onClick={onLogout}>Log out</button>
    </main>
  )
}