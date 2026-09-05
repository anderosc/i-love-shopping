import { useState } from 'react'
import type { FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { Link } from 'react-router-dom'
import { googleLoginUrl, login as loginRequest, register } from '../../api/authApi'
import Button from '../../components/button/Button'
import CheckboxInput from '../../components/input/CheckboxInput'
import Input from '../../components/input/Input'
import { useAuth } from '../../context/useAuth'
import type { AuthMode } from '../../types/auth'

type AuthPageProps = {
  initialMode: AuthMode
}

function AuthPage({ initialMode }: AuthPageProps) {
  const navigate = useNavigate()
  const { login } = useAuth()
  const [mode, setMode] = useState<AuthMode>(initialMode)
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [repeatedPassword, setRepeatedPassword] = useState('')
  const [captchaChecked, setCaptchaChecked] = useState(false)
  const [error, setError] = useState('')
  const [status, setStatus] = useState('')
  const [loading, setLoading] = useState(false)

  const handleModeChange = (nextMode: AuthMode) => {
    setMode(nextMode)
    setError('')
    setStatus('')
    navigate(nextMode === 'login' ? '/login' : '/signup', { replace: true })
  }

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()

    if (!captchaChecked) {
      setError('Please confirm the CAPTCHA before continuing.')
      return
    }

    setLoading(true)
    setError('')
    setStatus('')

    if (mode === 'register' && password !== repeatedPassword) {
      setError('Passwords do not match.')
      setLoading(false)
      return
    }

    try {
      const data = mode === 'login'
        ? await loginRequest(email, password)
        : await register(email, password, repeatedPassword)

      if (mode === 'login') {
        login(data.token)
        navigate('/')
      } else {
        setEmail('')
        setPassword('')
        setRepeatedPassword('')
        setCaptchaChecked(false)
        setStatus('Registration successful! Please check your email to confirm your account.')
      }
    } catch (submitError) {
      setError(submitError instanceof Error ? submitError.message : 'Unexpected error')
    } finally {
      setLoading(false)
    }
  }

  const openGoogleLogin = () => {
    window.location.href = googleLoginUrl()
  }

  return (
    <main className="login-page">
      <section className="login-card">
        <div className="login-header">
          <p className="eyebrow">Test authentication</p>
          <h1>{mode === 'login' ? 'Login' : 'Create account'}</h1>
        </div>

        <div className="toggle-row" role="tablist" aria-label="Authentication method">
          {[
            { value: 'login' as const, label: 'Login' },
            { value: 'register' as const, label: 'Register' },
          ].map((option) => (
            <Button
              key={option.value}
              type="button"
              className={`tab ${mode === option.value ? 'active' : ''}`}
              onClick={() => handleModeChange(option.value)}
            >
              {option.label}
            </Button>
          ))}
        </div>

        <form onSubmit={handleSubmit} className="login-form">
          <Input
            id="email"
            label="Email"
            type="email"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            placeholder="you@example.com"
            required
          />
          <Input
            id="password"
            label="Password"
            type="password"
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            placeholder="••••••••"
            required
          />
          {mode === 'register' && (
            <Input
              id="repeated-password"
              label="Repeat password"
              type="password"
              value={repeatedPassword}
              onChange={(event) => setRepeatedPassword(event.target.value)}
              placeholder="••••••••"
              required
            />
          )}

          <Link to="/forgotpassword">Forgot password?</Link>
          <CheckboxInput
            className="captcha-row"
            label="I am not a robot"
            checked={captchaChecked}
            onChange={(event) => setCaptchaChecked(event.target.checked)}
          />

          {error && <p className="error-message">{error}</p>}
          {status && <p className="success-message">{status}</p>}

          <Button type="submit" disabled={loading}>
            {loading
              ? mode === 'login'
                ? 'Signing in...'
                : 'Registering...'
              : mode === 'login'
                ? 'Login'
                : 'Register'}
          </Button>
        </form>

        <div className="divider">
          <span>or</span>
        </div>

        <Button type="button" variant="google" onClick={openGoogleLogin}>
          {mode === 'login' ? 'Continue with Google' : 'Register with Google'}
        </Button>
      </section>
    </main>
  )
}

export default AuthPage
