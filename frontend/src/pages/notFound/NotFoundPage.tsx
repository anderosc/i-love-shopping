import { Link } from 'react-router-dom'
import './NotFoundPage.css'

export default function NotFoundPage() {
  return (
    <main className="not-found-page">
      <section className="not-found-card">
        <p className="not-found-code">404</p>
        <h1>Page not found</h1>
        <p className="not-found-copy">
          The page you tried to open does not exist or may have been moved. Use the links below to get back to the main store.
        </p>
        <div className="not-found-actions">
          <Link to="/" className="not-found-primary-link">
            Go to home
          </Link>
          <Link to="/shop" className="not-found-secondary-link">
            Browse products
          </Link>
        </div>
      </section>
    </main>
  )
}