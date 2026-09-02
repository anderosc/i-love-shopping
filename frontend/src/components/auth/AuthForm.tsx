import type { FormEvent } from 'react'
import Button from '../ui/Button'
import Input from '../ui/Input'
import type { AuthMode } from '../../types/auth'

type AuthFormProps = {
  mode: AuthMode
  email: string
  password: string
  captchaChecked: boolean
  error: string
  status: string
  loading: boolean
  onModeChange: (mode: AuthMode) => void
  onEmailChange: (email: string) => void
  onPasswordChange: (password: string) => void
  onCaptchaChange: (checked: boolean) => void
  onSubmit: (event: FormEvent<HTMLFormElement>) => void
  onGoogleLogin: () => void
}

function AuthForm({
  mode,
  email,
  password,
  captchaChecked,
  error,
  status,
  loading,
  onModeChange,
  onEmailChange,
  onPasswordChange,
  onCaptchaChange,
  onSubmit,
  onGoogleLogin,
}: AuthFormProps) {
  return (
    <main className="login-page">
      <section className="login-card">
        <div className="login-header">
          <p className="eyebrow">Test authentication</p>
          <h1>{mode === 'login' ? 'Sign in' : 'Create account'}</h1>
        </div>

        <div className="toggle-row" role="tablist" aria-label="Authentication method">
          <Button
            type="button"
            className={`tab ${mode === 'login' ? 'active' : ''}`}
            onClick={() => onModeChange('login')}
          >
            Login
          </Button>
          <Button
            type="button"
            className={`tab ${mode === 'register' ? 'active' : ''}`}
            onClick={() => onModeChange('register')}
          >
            Register
          </Button>
        </div>

        <form onSubmit={onSubmit} className="login-form">
          <Input
            id="email"
            label="Email"
            type="email"
            value={email}
            onChange={(event) => onEmailChange(event.target.value)}
            placeholder="you@example.com"
            required
          />

          <Input
            id="password"
            label="Password"
            type="password"
            value={password}
            onChange={(event) => onPasswordChange(event.target.value)}
            placeholder="••••••••"
            required
          />

          <label className="captcha-row">
            <input
              type="checkbox"
              checked={captchaChecked}
              onChange={(event) => onCaptchaChange(event.target.checked)}
            />
            <span>I am not a robot</span>
          </label>

          {error && <p className="error-message">{error}</p>}
          {status && <p className="success-message">{status}</p>}

          <Button type="submit" disabled={loading}>
            {loading ? (mode === 'login' ? 'Signing in...' : 'Registering...') : mode === 'login' ? 'Login' : 'Register'}
          </Button>
        </form>

        <div className="divider">
          <span>or</span>
        </div>

        <Button type="button" variant="google" onClick={onGoogleLogin}>
          {mode === 'login' ? 'Continue with Google' : 'Register with Google'}
        </Button>
      </section>
    </main>
  )
}

export default AuthForm
