import { useState } from 'react'

// Sends data to the backend as JSON
function postJson(url, data) {
  return fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data),
  })
}

export default function App() {
  const [isRegister, setIsRegister] = useState(false)
  const [form, setForm] = useState({ name: '', email: '', password: '' })
  const [message, setMessage] = useState('')
  const [token, setToken] = useState(localStorage.getItem('token'))

  // Keeps the form values in step with what is typed
  function handleChange(e) {
    setForm({ ...form, [e.target.name]: e.target.value })
  }

  async function handleSubmit(e) {
    e.preventDefault() // stop the page from reloading
    setMessage('')

    const url = isRegister ? '/auth/register' : '/auth/login'
    const response = await postJson(url, form)

    if (!response.ok) {
      setMessage(isRegister
        ? 'Could not register. Check your details (password: 8+ characters).'
        : 'Wrong email or password.')
    } else if (isRegister) {
      setIsRegister(false)
      setMessage('Account created. Please log in.')
    } else {
      const newToken = await response.text()
      localStorage.setItem('token', newToken) // stay logged in after refresh
      setToken(newToken)
    }
  }

  function logout() {
    localStorage.removeItem('token')
    setToken(null)
  }

  if (token) {
    return (
      <main>
        <h2>You are logged in</h2>
        <button onClick={logout}>Log out</button>
      </main>
    )
  }

  return (
    <main>
      <h2>{isRegister ? 'Register' : 'Log in'}</h2>

      <form onSubmit={handleSubmit}>
        {isRegister && (
          <p><input name="name" placeholder="Name" onChange={handleChange} required /></p>
        )}
        <p><input name="email" type="email" placeholder="Email" onChange={handleChange} required /></p>
        <p><input name="password" type="password" placeholder="Password" onChange={handleChange} required /></p>
        <button type="submit">{isRegister ? 'Register' : 'Log in'}</button>
      </form>

      <p>{message}</p>
      <button onClick={() => { setIsRegister(!isRegister); setMessage('') }}>
        {isRegister ? 'I already have an account' : 'Create an account'}
      </button>
    </main>
  )
}