import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { getAdminOrders, getAdminProducts, getAdminReviews } from '../../api/adminApi'
import { useAuth } from '../../context/useAuth'
import { ADMIN_MENU, AdminLayout } from './AdminLayout'

export default function AdminPage() {
  const { token } = useAuth()
  const [activeProductCount, setActiveProductCount] = useState(0)
  const [orderCount, setOrderCount] = useState(0)
  const [reviewCount, setReviewCount] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    const loadData = async () => {
      try {
        setLoading(true)
        setError(null)
        const [products, orders, reviews] = await Promise.all([
          getAdminProducts(token),
          getAdminOrders(token),
          getAdminReviews(token),
        ])
        setActiveProductCount(products.filter((product) => product.active).length)
        setOrderCount(orders.length)
        setReviewCount(reviews.length)
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Could not load admin data.')
      } finally {
        setLoading(false)
      }
    }

    void loadData()
  }, [token])

  return (
    <AdminLayout title="Overview" description="Pick a section from the menu to manage the shop." error={error}>
      <section className="admin-hero-stats">
        <div>
          <strong>{loading ? '…' : activeProductCount}</strong>
          <span>active products</span>
        </div>
        <div>
          <strong>{loading ? '…' : orderCount}</strong>
          <span>tracked orders</span>
        </div>
        <div>
          <strong>{loading ? '…' : reviewCount}</strong>
          <span>reviews to moderate</span>
        </div>
      </section>

      <section className="admin-menu-grid">
        {ADMIN_MENU.filter((item) => item.to !== '/admin').map((item) => (
          <Link key={item.to} to={item.to} className="admin-card admin-menu-card">
            <h2>{item.label}</h2>
            <p>{item.description}</p>
          </Link>
        ))}
      </section>
    </AdminLayout>
  )
}
