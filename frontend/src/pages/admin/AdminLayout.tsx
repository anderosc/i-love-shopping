import type { ReactNode } from 'react'
import { NavLink } from 'react-router-dom'
import './AdminPage.css'

export const ADMIN_MENU = [
  { to: '/admin', label: 'Overview', description: 'Key numbers and quick links.', end: true },
  { to: '/admin/products', label: 'Products', description: 'Create, edit, and remove catalog products.' },
  { to: '/admin/productimages', label: 'Product Images', description: 'Upload and remove product pictures.' },
  { to: '/admin/categories', label: 'Categories', description: 'Create, edit, and remove categories.' },
  { to: '/admin/bulkuploads', label: 'Bulk Uploads', description: 'Import products from CSV or JSON files.' },
  { to: '/admin/deliveryoptions', label: 'Delivery Options', description: 'Create, edit, or disable delivery methods.' },
  { to: '/admin/orderstatus', label: 'Order Status', description: 'Review orders and record manual status changes.' },
  { to: '/admin/refunds', label: 'Refunds', description: 'Issue refunds and track their processing.' },
  { to: '/admin/reviewmoderation', label: 'Review Moderation', description: 'Remove unsuitable product reviews.' },
  { to: '/admin/userroles', label: 'User Roles', description: 'Assign roles to users.' },
] as const

type AdminLayoutProps = {
  title: string
  description: string
  children: ReactNode
  error?: string | null
  successMessage?: string | null
}

export function AdminLayout({ title, description, children, error, successMessage }: AdminLayoutProps) {
  return (
    <main className="admin-page">
      <div className="admin-shell">
        <nav className="admin-nav" aria-label="Admin sections">
          {ADMIN_MENU.map((item) => (
            <NavLink key={item.to} to={item.to} end={'end' in item && item.end}>
              {item.label}
            </NavLink>
          ))}
        </nav>

        <section className="admin-hero">
          <div>
            <p className="admin-kicker">Admin Console</p>
            <h1>{title}</h1>
            <p>{description}</p>
          </div>
        </section>

        {error && <div className="admin-banner admin-banner-error">{error}</div>}
        {successMessage && <div className="admin-banner admin-banner-success">{successMessage}</div>}

        {children}
      </div>
    </main>
  )
}
