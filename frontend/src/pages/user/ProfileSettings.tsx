import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { getCountries, type CountryPhone } from '../../api/countryApi'
import Button from '../../components/button/Button'
import Input from '../../components/input/Input'
import {
  getTwoFactorStatus,
  getUserProfile,
  setupTwoFactor,
  updateUserProfile,
  verifyTwoFactor,
  type TwoFactorStatus,
  type TwoFactorSetup,
  type UserProfile,
} from '../../api/userApi'
import { useAuth } from '../../context/useAuth'
import QRCode from 'react-qr-code'

type ProfileForm = Omit<UserProfile, 'id'>

const emptyProfile: ProfileForm = {
  email: '',
  firstName: '',
  lastName: '',
  phoneNumber: '',
}

function profileToForm(data: ProfileForm): ProfileForm {
  return {
    email: data.email ?? '',
    firstName: data.firstName ?? '',
    lastName: data.lastName ?? '',
    phoneNumber: data.phoneNumber ?? '',
  }
}

function ProfileSettings() {
  const { token } = useAuth()
  const [profile, setProfile] = useState<ProfileForm>(emptyProfile)
  const [countries, setCountries] = useState<CountryPhone[]>([])
  const [phoneCountryCode, setPhoneCountryCode] = useState('')
  const [phoneNumber, setPhoneNumber] = useState('')
  const [loading, setLoading] = useState(true)
  const [twoFactorStatus, setTwoFactorStatus] = useState<TwoFactorStatus | null>(null)
  const [twoFactorSetup, setTwoFactorSetup] = useState<TwoFactorSetup | null>(null)
  const [recoveryCodes, setRecoveryCodes] = useState<string[]>([])
  const [twoFactorLoading, setTwoFactorLoading] = useState(true)
  const [twoFactorError, setTwoFactorError] = useState('')
  const [twoFactorCode, setTwoFactorCode] = useState('')
  const [twoFactorStarting, setTwoFactorStarting] = useState(false)
  const [twoFactorVerifying, setTwoFactorVerifying] = useState(false)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [status, setStatus] = useState('')

  useEffect(() => {
    let active = true

    getCountries()
      .then((data) => {
        if (active) {
          setCountries(data)
        }
      })
      .catch(() => {})

    getUserProfile(token)
      .then((data) => {
        if (active) {
          const nextProfile = profileToForm(data)
          setProfile(nextProfile)

          const savedPhone = (nextProfile.phoneNumber ?? '').trim()
          const digits = savedPhone.replace(/\D/g, '')

          if (!digits) {
            setPhoneCountryCode('')
            setPhoneNumber('')
            return
          }

          if (savedPhone.startsWith('+')) {
            const matchedCountry = [...countries]
              .sort((left, right) => right.dialCode.length - left.dialCode.length)
              .find((country) => digits.startsWith(country.dialCode.replace(/\D/g, '')))

            if (matchedCountry) {
              const countryDigits = matchedCountry.dialCode.replace(/\D/g, '')
              setPhoneCountryCode(matchedCountry.code)
              setPhoneNumber(digits.slice(countryDigits.length))
              return
            }
          }

          setPhoneCountryCode('')
          setPhoneNumber(digits)
        }
      })
      .catch((loadError) => {
        if (active) {
          setError(loadError instanceof Error ? loadError.message : 'Could not load the user profile.')
        }
      })
      .finally(() => {
        if (active) {
          setLoading(false)
        }
      })

    getTwoFactorStatus(token)
      .then((data) => {
        if (active) {
          setTwoFactorStatus(data)
        }
      })
      .catch((loadError) => {
        if (active) {
          setTwoFactorError(loadError instanceof Error ? loadError.message : 'Could not load 2FA status.')
        }
      })
      .finally(() => {
        if (active) {
          setTwoFactorLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [countries, token])

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setSaving(true)
    setError('')
    setStatus('')

    try {
      if ((phoneCountryCode && !phoneNumber) || (!phoneCountryCode && phoneNumber)) {
        throw new Error('Select a calling code and enter a phone number, or leave both phone fields empty.')
      }

      const selectedPhoneCountry = countries.find((country) => country.code === phoneCountryCode)
      const normalizedPhoneNumber =
        phoneNumber && selectedPhoneCountry
          ? `+${selectedPhoneCountry.dialCode.replace(/\D/g, '')}${phoneNumber}`
          : ''

      const updatedProfile = await updateUserProfile(token, {
        ...profile,
        phoneNumber: normalizedPhoneNumber,
      })
      setProfile(profileToForm(updatedProfile))
      setStatus('Profile settings saved.')
    } catch (saveError) {
      setError(saveError instanceof Error ? saveError.message : 'Could not save the user profile.')
    } finally {
      setSaving(false)
    }
  }

  const handleStartTwoFactor = async () => {
    setTwoFactorStarting(true)
    setTwoFactorError('')

    try {
      setTwoFactorSetup(await setupTwoFactor(token))
    } catch (setupError) {
      setTwoFactorError(setupError instanceof Error ? setupError.message : 'Could not start 2FA setup.')
    } finally {
      setTwoFactorStarting(false)
    }
  }

  const handleVerifyTwoFactor = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setTwoFactorVerifying(true)
    setTwoFactorError('')

    try {
      const activation = await verifyTwoFactor(token, twoFactorCode)
      setTwoFactorStatus(activation)
      setRecoveryCodes(activation.recoveryCodes)
      setTwoFactorSetup(null)
      setTwoFactorCode('')
    } catch (verifyError) {
      setTwoFactorError(verifyError instanceof Error ? verifyError.message : 'Could not verify the 2FA code.')
    } finally {
      setTwoFactorVerifying(false)
    }
  }

  return (
    <main className="profile-settings-page">
      <section className="profile-settings-card">
        <p className="eyebrow">Your account</p>
        <h1>Profile settings</h1>
      <br/>
        <p className="profile-settings-intro">Update the details used for your shopping account.</p>

        {loading ? (
          <p>Loading your profile...</p>
        ) : (
          <form className="profile-settings-form" onSubmit={handleSubmit}>
            <Input
              id="profile-email"
              label="Email"
              type="email"
              value={profile.email}
              onChange={(event) => setProfile({ ...profile, email: event.target.value })}
              required
            />
            <Input
              id="profile-first-name"
              label="First name"
              value={profile.firstName ?? ''}
              onChange={(event) => setProfile({ ...profile, firstName: event.target.value })}
            />
            <Input
              id="profile-last-name"
              label="Last name"
              value={profile.lastName ?? ''}
              onChange={(event) => setProfile({ ...profile, lastName: event.target.value })}
            />
            <div className="profile-phone-fields">
              <label className="form-field" htmlFor="profile-phone-code">
                Calling code
                <select
                  id="profile-phone-code"
                  value={phoneCountryCode}
                  onChange={(event) => setPhoneCountryCode(event.target.value)}
                >
                  <option value="">Select code</option>
                  {countries.map((country) => (
                    <option key={country.code} value={country.code}>
                      {country.dialCode} {country.name}
                    </option>
                  ))}
                </select>
              </label>
              <Input
                id="profile-phone"
                label="Phone number"
                type="tel"
                inputMode="numeric"
                pattern="[0-9]{4,14}"
                title="Enter 4 to 14 digits."
                value={phoneNumber}
                onChange={(event) => setPhoneNumber(event.target.value.replace(/\D/g, ''))}
              />
            </div>

            {error && <p className="error-message">{error}</p>}
            {status && <p className="success-message">{status}</p>}
            <Button type="submit" disabled={saving}>
              {saving ? 'Saving...' : 'Save changes'}
            </Button>
          </form>
        )}

        <section className="profile-settings-section" aria-labelledby="two-factor-heading">
          <div>
            <p className="section-eyebrow">Security</p>
            <h2 id="two-factor-heading">Two-factor authentication</h2>
            <p className="section-description">
              Add an extra layer of protection to your account.
            </p>
          </div>

          {twoFactorLoading ? (
            <p className="section-state">Loading 2FA status...</p>
          ) : (
            <>
              {twoFactorError && <p className="error-message">{twoFactorError}</p>}

              <div className={`two-factor-status ${twoFactorStatus?.enabled ? 'enabled' : 'disabled'}`}>
                <span className="two-factor-status-dot" aria-hidden="true" />
                <span>{twoFactorStatus?.enabled ? 'Enabled' : 'Disabled'}</span>
              </div>

              {!twoFactorStatus?.enabled && !twoFactorSetup && (
                <Button type="button" onClick={() => void handleStartTwoFactor()} disabled={twoFactorStarting}>
                  {twoFactorStarting ? 'Preparing...' : 'Activate'}
                </Button>
              )}

              {!twoFactorStatus?.enabled && twoFactorSetup && (
                <div className="two-factor-setup">
                  <p className="setup-instructions">
                    Scan this QR code with your authenticator app, then enter the six-digit code it provides.
                  </p>
                  <div className="two-factor-qr">
                    <QRCode value={twoFactorSetup.otpauthUri} size={190} />
                  </div>
                  <p className="two-factor-secret">
                    Manual setup key: <strong>{twoFactorSetup.secret}</strong>
                  </p>
                  <form className="two-factor-verify-form" onSubmit={handleVerifyTwoFactor}>
                    <Input
                      id="two-factor-code"
                      label="Authenticator code"
                      inputMode="numeric"
                      pattern="[0-9]{6}"
                      maxLength={6}
                      value={twoFactorCode}
                      onChange={(event) => setTwoFactorCode(event.target.value.replace(/\D/g, '').slice(0, 6))}
                      required
                    />
                    <Button type="submit" disabled={twoFactorVerifying || twoFactorCode.length !== 6}>
                      {twoFactorVerifying ? 'Verifying...' : 'Confirm activation'}
                    </Button>
                  </form>
                </div>
              )}

              {twoFactorStatus?.enabled && recoveryCodes.length > 0 && (
                <div className="recovery-codes" role="status">
                  <h3>Save your recovery codes</h3>
                  <p>
                    Each code can be used once if you lose access to your authenticator app.
                    They will not be shown again.
                  </p>
                  <div className="recovery-code-list">
                    {recoveryCodes.map((code) => (
                      <code key={code}>{code}</code>
                    ))}
                  </div>
                </div>
              )}
            </>
          )}
        </section>
      </section>
    </main>
  )
}

export default ProfileSettings
