
import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import Button from '../../components/button/Button'
import Input from '../../components/input/Input'
import {
    changePassword,
    requestPasswordReset,
    verifyPasswordResetCode,
} from '../../api/forgotPasswordApi'
import { validatePassword } from '../../utils/validation'

type ForgotPasswordStep = 'email' | 'code' | 'password' | 'complete'

function ForgotPassword() {
    const [step, setStep] = useState<ForgotPasswordStep>('email')
    const [email, setEmail] = useState('')
    const [code, setCode] = useState('')
    const [password, setPassword] = useState('')
    const [repeatPassword, setRepeatPassword] = useState('')
    const [resetToken, setResetToken] = useState('')
    const [message, setMessage] = useState('')
    const [error, setError] = useState('')
    const [loading, setLoading] = useState(false)

    const clearFeedback = () => {
        setMessage('')
        setError('')
    }

    const handleSendCode = async (event: FormEvent<HTMLFormElement>) => {
        event.preventDefault()
        clearFeedback()
        setLoading(true)

        try {
            const data = await requestPasswordReset(email)

            setMessage(data.message || 'Verification email sent.')
            setStep('code')
        } catch (requestError) {
            setError(requestError instanceof Error ? requestError.message : 'Unexpected error')
        } finally {
            setLoading(false)
        }
    }

    const handleVerifyCode = async (event: FormEvent<HTMLFormElement>) => {
        event.preventDefault()
        clearFeedback()

        const numericCode = Number(code)
        if (!Number.isInteger(numericCode) || code.length !== 6) {
            setError('Please enter the six-digit verification code.')
            return
        }

        setLoading(true)

        try {
            const data = await verifyPasswordResetCode(email, numericCode)

            if (!data.resetToken) {
                throw new Error('Password reset verification did not complete.')
            }
            setResetToken(data.resetToken)
            setMessage(data.message || 'Code verified. You can reset your password.')
            setStep('password')
        } catch (requestError) {
            setError(requestError instanceof Error ? requestError.message : 'Unexpected error')
        } finally {
            setLoading(false)
        }
    }

    const handleChangePassword = async (event: FormEvent<HTMLFormElement>) => {
        event.preventDefault()
        clearFeedback()

        const passwordError = validatePassword(password, repeatPassword)
        if (passwordError) {
            setError(passwordError)
            return
        }

        setLoading(true)

        try {
            const data = await changePassword(email, password, repeatPassword, resetToken)

            setMessage(data.message || 'Password has been changed.')
            setStep('complete')
        } catch (requestError) {
            setError(requestError instanceof Error ? requestError.message : 'Unexpected error')
        } finally {
            setLoading(false)
        }
    }

    const feedback = error ? <p className="error-message">{error}</p> : message && <p className="success-message">{message}</p>

    return (
        <main className="login-page">
            <section className="login-card">
                <div className="login-header">
                    <p className="eyebrow">Account recovery</p>
                    <h1>{step === 'complete' ? 'Password changed' : 'Forgot password?'}</h1>
                </div>

                {step === 'email' && (
                    <form onSubmit={handleSendCode} className="login-form">
                        <Input
                            id="forgot-email"
                            label="Email"
                            type="email"
                            value={email}
                            onChange={(event) => setEmail(event.target.value)}
                            placeholder="you@example.com"
                            required
                        />
                        {feedback}
                        <Button type="submit" disabled={loading}>
                            {loading ? 'Sending...' : 'Send verification code'}
                        </Button>
                    </form>
                )}

                {step === 'code' && (
                    <form onSubmit={handleVerifyCode} className="login-form">
                        <Input
                            id="verification-code"
                            label="Verification code"
                            type="text"
                            inputMode="numeric"
                            value={code}
                            onChange={(event) => setCode(event.target.value)}
                            placeholder="123456"
                            maxLength={6}
                            required
                        />
                        {feedback}
                        <Button type="submit" disabled={loading}>
                            {loading ? 'Checking...' : 'Verify code'}
                        </Button>
                    </form>
                )}

                {step === 'password' && (
                    <form onSubmit={handleChangePassword} className="login-form">
                        <Input
                            id="new-password"
                            label="New password"
                            type="password"
                            value={password}
                            onChange={(event) => setPassword(event.target.value)}
                            minLength={8}
                            required
                        />
                        <Input
                            id="repeat-password"
                            label="Repeat password"
                            type="password"
                            value={repeatPassword}
                            onChange={(event) => setRepeatPassword(event.target.value)}
                            minLength={8}
                            required
                        />
                        {feedback}
                        <Button type="submit" disabled={loading}>
                            {loading ? 'Changing...' : 'Change password'}
                        </Button>
                    </form>
                )}

                {step === 'complete' && (
                    <div className="login-form">
                        {feedback}
                        <Link to="/login">Back to login</Link>
                    </div>
                )}
            </section>
        </main>
    )
}

export default ForgotPassword;