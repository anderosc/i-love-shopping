import { useEffect, useState } from 'react'
import { approveAdminReview, deleteAdminReview, getAdminReviews } from '../../../api/adminApi'
import { useAuth } from '../../../context/useAuth'
import type { AdminReview } from '../../../types/admin'
import { AdminLayout } from '../AdminLayout'

export const Reviews = () => {
  const { token } = useAuth()
  const [reviews, setReviews] = useState<AdminReview[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [successMessage, setSuccessMessage] = useState<string | null>(null)

  useEffect(() => {
    const loadData = async () => {
      try {
        setLoading(true)
        setError(null)
        setReviews(await getAdminReviews(token))
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Could not load reviews.')
      } finally {
        setLoading(false)
      }
    }

    void loadData()
  }, [token])

  const handleApproveReview = async (reviewId: number) => {
    setError(null)
    setSuccessMessage(null)
    try {
      await approveAdminReview(token, reviewId)
      setReviews((current) => current.filter((review) => review.id !== reviewId))
      setSuccessMessage('Review approved and now visible to shoppers.')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not approve the review.')
    }
  }

  const handleDeleteReview = async (reviewId: number) => {
    setError(null)
    setSuccessMessage(null)
    try {
      await deleteAdminReview(token, reviewId)
      setReviews((current) => current.filter((review) => review.id !== reviewId))
      setSuccessMessage('Review removed.')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not remove the review.')
    }
  }

  return (
    <AdminLayout
      title="Review Moderation"
      description="Review user feedback and remove unsuitable product reviews."
      error={error}
      successMessage={successMessage}
    >
      <section className="admin-card admin-users-card">
        <div className="admin-list admin-list-scrollable">
          {loading ? (
            <p>Loading reviews...</p>
          ) : reviews.length === 0 ? (
            <div className="admin-empty-state">No reviews are waiting for moderation.</div>
          ) : (
            reviews.map((review) => (
              <article key={review.id} className="admin-review-card">
                <div className="admin-review-head">
                  <div>
                    <strong>{review.productName}</strong>
                    <p>{review.reviewerName} • {review.reviewerEmail}</p>
                  </div>
                  <div className="admin-order-meta">
                    <span>⭐ {review.rating}</span>
                    <span>{new Date(review.createdAt).toLocaleDateString()}</span>
                  </div>
                </div>
                <p className="admin-review-body">{review.body}</p>
                <div className="admin-inline-actions">
                  <span className="admin-status-chip inactive">Helpful {review.helpfulVotes}</span>
                  <button type="button" className="add-cart-primary-btn" onClick={() => void handleApproveReview(review.id)}>
                    Approve review
                  </button>
                  <button type="button" className="admin-danger-btn" onClick={() => void handleDeleteReview(review.id)}>
                    Remove review
                  </button>
                </div>
              </article>
            ))
          )}
        </div>
      </section>
    </AdminLayout>
  )
}
