import { Link } from 'react-router-dom'
import { mediaUrl } from '../../config/apiconfig'
import { useCart } from '../../context/useCart'
import './ShoppingCart.css'

export default function ShoppingCart() {
  const { cart, loading, error, updateItem, removeItem, clearCart } = useCart()

  return (
    <main className="shopping-cart-page">
      <div className="shopping-cart-container">
        <h1>Your Shopping Cart</h1>

        {error && <p className="cart-error">{error}</p>}

        {loading ? (
          <div className="cart-status-box">
            <h3>Loading your cart...</h3>
          </div>
        ) : cart.items.length === 0 ? (
          <div className="cart-status-box">
            <h3>Your cart is empty</h3>
            <p>Browse the shop and add some products to get started.</p>
            <Link to="/shop" className="cart-shop-link">
              Continue shopping
            </Link>
          </div>
        ) : (
          <>
            <ul className="cart-item-list">
              {cart.items.map((item) => (
                <li key={item.id} className="cart-item-row">
                  <Link to={`/shop/product/${item.productId}`} className="cart-item-thumb-wrap">
                    <img
                      src={mediaUrl(item.productImageUrl) || `https://picsum.photos/seed/${item.productSlug}/200/200`}
                      alt={item.productName}
                      className="cart-item-thumb"
                      onError={(e) => {
                        ;(e.target as HTMLImageElement).src = `https://picsum.photos/seed/${item.productSlug}/200/200`
                      }}
                    />
                  </Link>
                  <Link to={`/shop/product/${item.productId}`} className="cart-item-name">
                    {item.productName}
                  </Link>
                  <span className="cart-item-price">
                    {cart.currency} {item.productPrice.toFixed(2)}
                  </span>
                  <div className="cart-item-quantity">
                    <button
                      type="button"
                      onClick={() => updateItem(item.productId, Math.max(1, item.quantity - 1)).catch(() => {})}
                      aria-label={`Decrease quantity of ${item.productName}`}
                    >
                      -
                    </button>
                    <span>{item.quantity}</span>
                    <button
                      type="button"
                      onClick={() => updateItem(item.productId, item.quantity + 1).catch(() => {})}
                      aria-label={`Increase quantity of ${item.productName}`}
                      disabled={item.quantity >= item.stockQuantity}
                    >
                      +
                    </button>
                  </div>
                  <span className="cart-item-line-total">
                    {cart.currency} {(item.productPrice * item.quantity).toFixed(2)}
                  </span>
                  <button
                    type="button"
                    className="cart-item-remove"
                    onClick={() => removeItem(item.productId).catch(() => {})}
                    aria-label={`Remove ${item.productName} from cart`}
                  >
                    Remove
                  </button>
                </li>
              ))}
            </ul>

            <div className="cart-summary">
              <button type="button" className="cart-clear-btn" onClick={() => clearCart().catch(() => {})}>
                Clear cart
              </button>
              <span className="cart-subtotal">
                Subtotal: {cart.currency} {cart.subtotal.toFixed(2)}
              </span>
            </div>

            <div className="cart-checkout-row">
              <Link to="/checkout" className="cart-checkout-btn">
                Proceed to Checkout
              </Link>
            </div>
          </>
        )}
      </div>
    </main>
  )
}
