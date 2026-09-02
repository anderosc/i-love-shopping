import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import './App.css'

type AuthMode = 'login' | 'register'

function App() {
  const [mode, setMode] = useState<AuthMode>('login')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [captchaChecked, setCaptchaChecked] = useState(false)
  const [token, setToken] = useState('')
  const [error, setError] = useState('')
  const [status, setStatus] = useState('')
  const [loading, setLoading] = useState(false)
  const [loggedIn, setLoggedIn] = useState(false)

  useEffect(() => {
    const params = new URLSearchParams(window.location.search)
    const isGoogleLogin = params.get('auth') === 'google'

    if (isGoogleLogin) {
      setLoggedIn(true)
      setStatus('Logged in successfully.')
    }
  }, [])

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault()

    if (!captchaChecked) {
      setError('Please confirm the CAPTCHA before continuing.')
      return
    }

    setLoading(true)
    setError('')
    setStatus('')

    try {
      const endpoint =
        mode === 'login' ? 'http://localhost:8080/auth/login' : 'http://localhost:8080/api/users/register'

      const response = await fetch(endpoint, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        credentials: 'include',
        body: JSON.stringify({ email, password }),
      })

      if (!response.ok) {
        const text = await response.text()
        throw new Error(text || 'Request failed')
      }

      const data = await response.json()

      if (mode === 'login') {
        setToken(data.token || 'No token returned')
        setLoggedIn(true)
        setStatus('Logged in successfully.')
      } else {
        setStatus('Registration successful! You can now log in.')
        setMode('login')
      }
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unexpected error')
    } finally {
      setLoading(false)
    }
  }

  const openGoogleLogin = () => {
    window.location.href = 'http://localhost:8080/oauth2/authorization/google'
  }

  const resetForm = () => {
    setLoggedIn(false)
    setToken('')
    setStatus('')
    setError('')
    setPassword('')
    setCaptchaChecked(false)
  }

  if (loggedIn) {
    return (
      <main className="login-page">
        <section className="login-card success-card">
          <div className="success-badge">✓</div>
          <h1>Logged in</h1>
          <p>You are successfully authenticated.</p>

          {token && (
            <div className="token-box">
              <strong>JWT token</strong>
              <textarea value={token} readOnly rows={6} />
            </div>
          )}

          <button type="button" className="secondary-button" onClick={resetForm}>
            Log out
          </button>
        </section>
      </main>
    )
  }

  return (
    <main className="login-page">
      <section className="login-card">
        <div className="login-header">
          <p className="eyebrow">Test authentication</p>
          <h1>{mode === 'login' ? 'Sign in' : 'Create account'}</h1>
        </div>

        <div className="toggle-row" role="tablist" aria-label="Authentication method">
          <button
            type="button"
            className={mode === 'login' ? 'tab active' : 'tab'}
            onClick={() => setMode('login')}
          >
            Login
          </button>
          <button
            type="button"
            className={mode === 'register' ? 'tab active' : 'tab'}
            onClick={() => setMode('register')}
          >
            Register
          </button>
        </div>

        <form onSubmit={handleSubmit} className="login-form">
          <label>
            Email
            <input
              type="email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              placeholder="you@example.com"
              required
            />
          </label>

          <label>
            Password
            <input
              type="password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              placeholder="••••••••"
              required
            />
          </label>

          <label className="captcha-row">
            <input
              type="checkbox"
              checked={captchaChecked}
              onChange={(event) => setCaptchaChecked(event.target.checked)}
            />
            <span>I am not a robot</span>
          </label>

          {error && <p className="error-message">{error}</p>}
          {status && <p className="success-message">{status}</p>}

          <button type="submit" disabled={loading}>
            {loading ? (mode === 'login' ? 'Signing in...' : 'Registering...') : mode === 'login' ? 'Login' : 'Register'}
          </button>
        </form>

        <div className="divider">
          <span>or</span>
        </div>

        <button type="button" className="google-button" onClick={openGoogleLogin}>
          Continue with Google
        </button>
      </section>
    </main>
  )
}

export default App
