import { useState } from 'react'
import type { FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import AuthForm from '../../components/auth/AuthForm'
import { useAuth } from '../../context/useAuth'
import { apiUrl } from '../../config/apiconfig'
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

    try {
      const endpoint = mode === 'login' ? apiUrl('/auth/login') : apiUrl('/api/users/register')
      const response = await fetch(endpoint, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        credentials: 'include',
        body: JSON.stringify({ email, password }),
      })

      if (!response.ok) {
        const text = await response.text()
        throw new Error(text || 'Request failed')
      }

      if (mode === 'login') {
        const data = await response.json()
        login(data.token)
        navigate('/')
      } else {
        await response.json()
        setStatus('Registration successful! You can now log in.')
        setMode('login')
        navigate('/login', { replace: true })
      }
    } catch (submitError) {
      setError(submitError instanceof Error ? submitError.message : 'Unexpected error')
    } finally {
      setLoading(false)
    }
  }

  const openGoogleLogin = () => {
    window.location.href = apiUrl('/oauth2/authorization/google?prompt=select_account')
  }

  return (
    <AuthForm
      mode={mode}
      email={email}
      password={password}
      captchaChecked={captchaChecked}
      error={error}
      status={status}
      loading={loading}
      onModeChange={handleModeChange}
      onEmailChange={setEmail}
      onPasswordChange={setPassword}
      onCaptchaChange={setCaptchaChecked}
      onSubmit={handleSubmit}
      onGoogleLogin={openGoogleLogin}
    />
  )
}

export default AuthPage
