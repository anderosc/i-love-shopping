import { useState } from 'react'
import { Link, NavLink } from 'react-router-dom'
import downIcon from '../../assets/down.png'
import { useAuth } from '../../context/useAuth'
import { useCart } from '../../context/useCart'
import Button from '../button/Button'
import LinkButton from '../button/LinkButton'
import './TopBar.css'

function TopBar() {
  const { isAuthenticated, logout } = useAuth()
  const { itemCount, cart } = useCart()
  const [menuOpen, setMenuOpen] = useState(false)
  const [profileMenuOpen, setProfileMenuOpen] = useState(false)

  const closeMenu = () => {
    setMenuOpen(false)
    setProfileMenuOpen(false)
  }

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
            <NavLink to="/shop" onClick={closeMenu}>
              Shop
            </NavLink>
            <a href="#about" onClick={closeMenu}>
              About
            </a>
          </nav>

          <div className="account-actions">
            <Link
              to="/cart"
              className="cart-link"
              onClick={closeMenu}
              aria-label={`Shopping cart, ${itemCount} item${itemCount === 1 ? '' : 's'}, total ${cart.currency} ${cart.subtotal.toFixed(2)}`}
            >
              <span className="cart-link-icon" aria-hidden="true">🛒</span>
              <span className="cart-link-total">
                {cart.currency} {cart.subtotal.toFixed(2)}
              </span>
              {itemCount > 0 && <span className="cart-badge">{itemCount}</span>}
            </Link>

            {isAuthenticated ? (
              <div className="profile-menu-container">
                <button
                  type="button"
                  className="profile-button"
                  aria-label="Open profile menu"
                  aria-expanded={profileMenuOpen}
                  aria-haspopup="menu"
                  onClick={() => setProfileMenuOpen((isOpen) => !isOpen)}
                >
                  <img src={downIcon} alt="" />
                </button>

                {profileMenuOpen && (
                  <div className="profile-menu" role="menu">
                    <Link to="/orders" onClick={closeMenu} role="menuitem">
                      Orders
                    </Link>
                    <Link to="/profilesettings" onClick={closeMenu} role="menuitem">
                      Profile settings
                    </Link>
                    <Button
                      variant="secondary"
                      onClick={() => {
                        closeMenu()
                        void logout()
                      }}
                    >
                      Log out
                    </Button>
                  </div>
                )}
              </div>
            ) : (
              <>
                <LinkButton to="/login" variant="secondary" onClick={closeMenu}>
                  Log in
                </LinkButton>
                <LinkButton to="/signup" onClick={closeMenu}>
                  Sign up
                </LinkButton>
              </>
            )}
          </div>
        </div>
      </div>
    </header>
  )
}

export default TopBar
