import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { Link } from 'react-router-dom'
import { googleLoginUrl, login as loginRequest, register, verifyTwoFactorLogin } from '../../api/authApi'
import Button from '../../components/button/Button'
import CheckboxInput from '../../components/input/CheckboxInput'
import Input from '../../components/input/Input'
import { useAuth } from '../../context/useAuth'
import type { AuthMode } from '../../types/auth'
import { validatePassword } from '../../utils/validation'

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
  const [error, setError] = useState(() =>
    new URLSearchParams(window.location.search).get('oauthError') === 'google'
      ? 'Google sign-in failed. Please try again or use email and password.'
      : '',
  )
  const [status, setStatus] = useState('')
  const [loading, setLoading] = useState(false)
  const [twoFactorChallenge, setTwoFactorChallenge] = useState('')
  const [twoFactorCode, setTwoFactorCode] = useState('')

  useEffect(() => {
    if (new URLSearchParams(window.location.search).get('oauthError') === 'google') {
      window.history.replaceState({}, document.title, '/login')
    }
  }, [])

  const handleModeChange = (nextMode: AuthMode) => {
    setMode(nextMode)
    setError('')
    setStatus('')
    setTwoFactorChallenge('')
    setTwoFactorCode('')
    navigate(nextMode === 'login' ? '/login' : '/signup', { replace: true })
  }

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()

    if (!captchaChecked && !twoFactorChallenge) {
      setError('Please confirm the CAPTCHA before continuing.')
      return
    }

    setLoading(true)
    setError('')
    setStatus('')

    if (mode === 'register') {
      const passwordError = validatePassword(password, repeatedPassword)
      if (passwordError) {
        setError(passwordError)
        setLoading(false)
        return
      }
    }

    try {
      const data = mode === 'login'
        ? twoFactorChallenge
          ? await verifyTwoFactorLogin(twoFactorChallenge, twoFactorCode)
          : await loginRequest(email, password)
        : await register(email, password, repeatedPassword)

      if (mode === 'login') {
        if (data.requiresTwoFactor && data.challengeToken) {
          setTwoFactorChallenge(data.challengeToken)
          setStatus('Enter the six-digit code from your authenticator app.')
          return
        }

        if (!data.token) {
          throw new Error('Login did not return an access token.')
        }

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
          {twoFactorChallenge ? (
            <div className="two-factor-login">
              <p>Two-factor authentication is enabled for this account.</p>
              <Input
                id="two-factor-login-code"
                label="Authenticator code"
                inputMode="numeric"
                pattern="[0-9]{6}"
                maxLength={6}
                value={twoFactorCode}
                onChange={(event) => setTwoFactorCode(event.target.value.replace(/\D/g, '').slice(0, 6))}
                placeholder="123456"
                required
              />
            </div>
          ) : (
            <>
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
                minLength={8}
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
              minLength={8}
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
            </>
          )}

          {error && <p className="error-message">{error}</p>}
          {status && <p className="success-message">{status}</p>}

          <Button type="submit" disabled={loading}>
            {loading
              ? twoFactorChallenge
                ? 'Verifying...'
                : mode === 'login'
                ? 'Signing in...'
                : 'Registering...'
              : twoFactorChallenge
                ? 'Confirm code'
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
