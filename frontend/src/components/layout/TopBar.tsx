import { useState } from 'react'
import { Link, NavLink } from 'react-router-dom'
import { useAuth } from '../../context/useAuth'
import Button from '../ui/Button'

function TopBar() {
  const { isAuthenticated, logout } = useAuth()
  const [menuOpen, setMenuOpen] = useState(false)

  const closeMenu = () => setMenuOpen(false)

  return (
    <header className="top-bar">
      <div className="top-bar-inner">
        <Link className="brand" to="/" onClick={closeMenu}>
          I Love Shopping
        </Link>

        <button
          type="button"
          className="menu-toggle"
          aria-label={menuOpen ? 'Close menu' : 'Open menu'}
          aria-expanded={menuOpen}
          onClick={() => setMenuOpen((isOpen) => !isOpen)}
        >
          <span />
          <span />
          <span />
        </button>

        <div className={`top-bar-content ${menuOpen ? 'open' : ''}`}>
          <nav className="main-nav" aria-label="Main navigation">
            <NavLink to="/" end onClick={closeMenu}>
              Home
            </NavLink>
            <a href="#shop" onClick={closeMenu}>
              Shop
            </a>
            <a href="#about" onClick={closeMenu}>
              About
            </a>
          </nav>

          <div className="account-actions">
            {isAuthenticated ? (
              <Button variant="secondary" onClick={logout}>
                Log out
              </Button>
            ) : (
              <>
                <Link className="login-link" to="/login" onClick={closeMenu}>
                  Log in
                </Link>
                <Link className="signup-link" to="/login?mode=register" onClick={closeMenu}>
                  Sign up
                </Link>
              </>
            )}
          </div>
        </div>
      </div>
    </header>
  )
}

export default TopBar
