import { useEffect, useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import QRCode from 'react-qr-code'
import Button from '../../components/button/Button'
import Input from '../../components/input/Input'
import { getTwoFactorStatus, setupTwoFactor, verifyTwoFactor, type TwoFactorSetup } from '../../api/userApi'
import { useAuth } from '../../context/useAuth'

function AdminTwoFactorRequiredPage() {
  const navigate = useNavigate()
  const { token } = useAuth()
  const [twoFactorSetup, setTwoFactorSetup] = useState<TwoFactorSetup | null>(null)
  const [twoFactorCode, setTwoFactorCode] = useState('')
  const [loading, setLoading] = useState(true)
  const [twoFactorLoading, setTwoFactorLoading] = useState(false)
  const [checking, setChecking] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    if (!token) {
      setLoading(false)
      return
    }

    setChecking(true)
    getTwoFactorStatus(token)
      .then((status) => {
        if (status.enabled) {
          navigate('/admin', { replace: true })
          return
        }
      })
      .catch((loadError) => {
        setError(loadError instanceof Error ? loadError.message : 'Could not load 2FA status.')
      })
      .finally(() => {
        setChecking(false)
        setLoading(false)
      })
  }, [navigate, token])

  const handleStartTwoFactor = async () => {
    if (!token) {
      setError('You are not signed in.')
      return
    }

    setTwoFactorLoading(true)
    setError('')

    try {
      const setup = await setupTwoFactor(token)
      setTwoFactorSetup(setup)
    } catch (setupError) {
      setError(setupError instanceof Error ? setupError.message : 'Could not start 2FA setup.')
    } finally {
      setTwoFactorLoading(false)
    }
  }

  const handleVerifyTwoFactor = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()

    if (!token) {
      setError('You are not signed in.')
      return
    }

    setTwoFactorLoading(true)
    setError('')

    try {
      await verifyTwoFactor(token, twoFactorCode)
      navigate('/admin', { replace: true })
    } catch (verifyError) {
      setError(verifyError instanceof Error ? verifyError.message : 'Could not verify the 2FA code.')
    } finally {
      setTwoFactorLoading(false)
    }
  }

  return (
    <main className="profile-settings-page">
      <section className="profile-settings-card">
        <p className="eyebrow">Admin security</p>
        <h1>Activate 2FA to continue</h1>
        <br />
        <p className="profile-settings-intro">
          This administrator account requires two-factor authentication before you can access the admin dashboard.
        </p>

        {loading || checking ? (
          <p>Checking your admin security settings...</p>
        ) : (
          <>
            {error && <p className="error-message">{error}</p>}

            {!twoFactorSetup ? (
              <Button type="button" onClick={() => void handleStartTwoFactor()} disabled={twoFactorLoading}>
                {twoFactorLoading ? 'Preparing...' : 'Set up authenticator'}
              </Button>
            ) : (
              <div className="two-factor-setup">
                <p className="setup-instructions">
                  Scan this QR code with your authenticator app, then enter the six-digit code it provides.
                </p>
                <div className="two-factor-qr">
                  <QRCode value={twoFactorSetup.otpauthUri} size={210} />
                </div>
                <p className="two-factor-secret">
                  Manual setup key: <strong>{twoFactorSetup.secret}</strong>
                </p>
                <form className="two-factor-verify-form" onSubmit={handleVerifyTwoFactor}>
                  <Input
                    id="admin-two-factor-code"
                    label="Authenticator code"
                    inputMode="numeric"
                    pattern="[0-9]{6}"
                    maxLength={6}
                    value={twoFactorCode}
                    onChange={(event) => setTwoFactorCode(event.target.value.replace(/\D/g, '').slice(0, 6))}
                    placeholder="123456"
                    required
                  />
                  <Button type="submit" disabled={twoFactorLoading || twoFactorCode.length !== 6}>
                    {twoFactorLoading ? 'Verifying...' : 'Activate and continue'}
                  </Button>
                </form>
              </div>
            )}
          </>
        )}
      </section>
    </main>
  )
}

export default AdminTwoFactorRequiredPage
