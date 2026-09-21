import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { submitSupportTicket } from '../../api/supportApi'
import { useAuth } from '../../context/useAuth'
import { getUserProfile } from '../../api/userApi'
import './SupportPage.css'

export default function SupportPage() {
  const { isAuthenticated, token } = useAuth()
  const [email, setEmail] = useState('')
  const [subject, setSubject] = useState('')
  const [message, setMessage] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  const [successMessage, setSuccessMessage] = useState('')

  useEffect(() => {
    if (!isAuthenticated) {
      return
    }

    void getUserProfile(token)
      .then((profile) => setEmail((current) => current || profile.email || ''))
      .catch(() => {})
  }, [isAuthenticated, token])

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setSubmitting(true)
    setError('')
    setSuccessMessage('')

    try {
      const result = await submitSupportTicket({ email, subject, message })
      setSubject('')
      setMessage('')
      setSuccessMessage(`Support request #${result.id} was sent successfully.`)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not send your support request.')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="support-page">
      <div className="support-shell">
        <section className="support-hero">
          <div className="support-hero-copy">
            <p className="support-kicker">Contact support</p>
            <h1>Need help with an order or product?</h1>
            <p>Send a message to the support team and we will follow up using the email address you provide.</p>
          </div>
          <div className="support-hero-card">
            <strong>Fastest answers</strong>
            <p>Include your order number, what happened, and what outcome you need.</p>
            <Link to="/orders">View your orders</Link>
          </div>
        </section>

        <section className="support-form-card">
          <div className="support-form-header">
            <h2>Support request</h2>
            <p>This form creates a support ticket and sends it to the team inbox.</p>
          </div>

          <form className="support-form" onSubmit={handleSubmit}>
            <label>
              Email
              <input type="email" required value={email} onChange={(event) => setEmail(event.target.value)} />
            </label>
            <label>
              Subject
              <input required value={subject} onChange={(event) => setSubject(event.target.value)} maxLength={255} />
            </label>
            <label>
              Message
              <textarea
                required
                rows={7}
                value={message}
                onChange={(event) => setMessage(event.target.value)}
                placeholder="Describe the issue, any order reference, and what you need help with."
              />
            </label>

            {error && <p className="support-error">{error}</p>}
            {successMessage && <p className="support-success">{successMessage}</p>}

            <button type="submit" className="support-submit-btn" disabled={submitting}>
              {submitting ? 'Sending...' : 'Send support request'}
            </button>
          </form>
        </section>
      </div>
    </main>
  )
}