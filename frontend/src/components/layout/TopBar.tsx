import { useEffect, useRef, useState } from 'react'
import { Link, NavLink } from 'react-router-dom'
import downIcon from '../../assets/down.png'
import { mediaUrl, PRODUCT_PLACEHOLDER_IMAGE } from '../../config/apiconfig'
import { useAuth } from '../../context/useAuth'
import { useCart } from '../../context/useCart'
import Button from '../button/Button'
import LinkButton from '../button/LinkButton'
import './TopBar.css'

function TopBar() {
  const { isAuthenticated, isAdmin, logout } = useAuth()
  const { itemCount, cart } = useCart()
  const [menuOpen, setMenuOpen] = useState(false)
  const [profileMenuOpen, setProfileMenuOpen] = useState(false)
  const [cartPreviewOpen, setCartPreviewOpen] = useState(false)
  const cartContainerRef = useRef<HTMLDivElement | null>(null)
  const profileContainerRef = useRef<HTMLDivElement | null>(null)

  useEffect(() => {
    const handlePointerDown = (event: MouseEvent) => {
      const target = event.target as Node

      if (cartContainerRef.current && !cartContainerRef.current.contains(target)) {
        setCartPreviewOpen(false)
      }
      if (profileContainerRef.current && !profileContainerRef.current.contains(target)) {
        setProfileMenuOpen(false)
      }
    }

    document.addEventListener('mousedown', handlePointerDown)
    return () => document.removeEventListener('mousedown', handlePointerDown)
  }, [])

  const previewItems = cart.items.slice(0, 4)

  const closeMenu = () => {
    setMenuOpen(false)
    setProfileMenuOpen(false)
    setCartPreviewOpen(false)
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
            <NavLink to="/about" onClick={closeMenu}>
              About
            </NavLink>
            <NavLink to="/support" onClick={closeMenu}>
              Support
            </NavLink>
          </nav>

          <div className="account-actions">
            <div className="cart-preview-container" ref={cartContainerRef}>
              <button
                type="button"
                className="cart-link cart-trigger"
                aria-label={`Shopping cart, ${itemCount} item${itemCount === 1 ? '' : 's'}, total ${cart.currency} ${cart.subtotal.toFixed(2)}`}
                aria-expanded={cartPreviewOpen}
                onClick={() => setCartPreviewOpen((current) => !current)}
              >
                <span className="cart-link-icon" aria-hidden="true">🛒</span>
                <span className="cart-link-total">
                  {cart.currency} {cart.subtotal.toFixed(2)}
                </span>
                {itemCount > 0 && <span className="cart-badge">{itemCount}</span>}
              </button>

              {cartPreviewOpen && (
                <div className="cart-preview-dropdown">
                  <div className="cart-preview-header">
                    <strong>Quick cart preview</strong>
                    <span>{itemCount} item{itemCount === 1 ? '' : 's'}</span>
                  </div>

                  {previewItems.length === 0 ? (
                    <p className="cart-preview-empty">Your cart is empty.</p>
                  ) : (
                    <div className="cart-preview-list">
                      {previewItems.map((item) => (
                        <Link
                          key={item.id}
                          to={`/products/${item.productSlug}`}
                          className="cart-preview-item"
                          onClick={closeMenu}
                        >
                          <img
                            src={mediaUrl(item.productImageUrl) || PRODUCT_PLACEHOLDER_IMAGE}
                            alt={item.productName}
                          />
                          <div>
                            <strong>{item.productName}</strong>
                            <span>Qty {item.quantity}</span>
                            <small>{cart.currency} {(item.productPrice * item.quantity).toFixed(2)}</small>
                          </div>
                        </Link>
                      ))}
                    </div>
                  )}

                  <div className="cart-preview-footer">
                    <div className="cart-preview-total-row">
                      <span>Subtotal</span>
                      <strong>{cart.currency} {cart.subtotal.toFixed(2)}</strong>
                    </div>
                    <div className="cart-preview-actions">
                      <Link to="/cart" className="cart-preview-link secondary" onClick={closeMenu}>
                        View cart
                      </Link>
                      <Link to="/checkout" className="cart-preview-link primary" onClick={closeMenu}>
                        Checkout
                      </Link>
                    </div>
                  </div>
                </div>
              )}
            </div>

            {isAuthenticated ? (
              <div className="profile-menu-container" ref={profileContainerRef}>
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
                    {isAdmin && (
                      <Link to="/admin" onClick={closeMenu} role="menuitem">
                        Admin
                      </Link>
                    )}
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
