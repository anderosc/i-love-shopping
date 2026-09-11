import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { getCategories, getProductById, getProductBySlug, getProductImagesByProductId } from '../../api/catalogApi'
import { mediaUrl } from '../../config/apiconfig'
import { useCart } from '../../context/useCart'
import type { Category, Product, ProductImage } from '../../types/catalog'
import './ProductPage.css'

export default function ProductPage() {
  const { id } = useParams<{ id: string }>()
  const { cart, addItem } = useCart()
  const [product, setProduct] = useState<Product | null>(null)
  const [category, setCategory] = useState<Category | null>(null)
  const [images, setImages] = useState<ProductImage[]>([])
  const [selectedImage, setSelectedImage] = useState<string>('')
  const [quantity, setQuantity] = useState(1)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [addedMessage, setAddedMessage] = useState<string | null>(null)
  const [cartError, setCartError] = useState<string | null>(null)

  useEffect(() => {
    if (!id) return

    const loadProduct = async () => {
      try {
        setLoading(true)
        setError(null)
        setAddedMessage(null)

        // Try fetching by ID (number) or slug
        let prod: Product
        const numericId = Number(id)
        if (!isNaN(numericId) && numericId > 0) {
          try {
            prod = await getProductById(numericId)
          } catch {
            prod = await getProductBySlug(id)
          }
        } else {
          prod = await getProductBySlug(id)
        }

        setProduct(prod)

        const [categoriesData, imagesData] = await Promise.all([
          getCategories().catch(() => [] as Category[]),
          getProductImagesByProductId(prod.id).catch(() => [] as ProductImage[]),
        ])

        const matchedCategory = categoriesData.find((c) => c.id === prod.categoryId) || null
        setCategory(matchedCategory)
        setImages(imagesData)

        const defaultImg =
          mediaUrl(imagesData.find((img) => img.primaryImage)?.imageUrl) ||
          mediaUrl(imagesData[0]?.imageUrl) ||
          `https://picsum.photos/seed/${prod.slug}/600/600`
        setSelectedImage(defaultImg)
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Failed to load product.')
      } finally {
        setLoading(false)
      }
    }

    void loadProduct()
  }, [id])

  const cartQuantityForProduct = product
    ? cart.items.find((item) => item.productId === product.id)?.quantity ?? 0
    : 0
  const remainingStock = product ? Math.max(0, product.stockQuantity - cartQuantityForProduct) : 0

  useEffect(() => {
    setQuantity((prev) => Math.min(Math.max(prev, 1), Math.max(remainingStock, 1)))
  }, [remainingStock])

  const handleQuantityChange = (delta: number) => {
    if (!product) return
    setQuantity((prev) => {
      const next = prev + delta
      if (next < 1) return 1
      if (next > remainingStock) return remainingStock
      return next
    })
  }

  const handleAddToCart = () => {
    if (!product) return
    setCartError(null)
    addItem(product.id, quantity)
      .then(() => {
        setAddedMessage(`Added ${quantity} item(s) to cart!`)
        setTimeout(() => setAddedMessage(null), 3000)
      })
      .catch((err) => {
        setCartError(err instanceof Error ? err.message : 'Could not add the item to the cart.')
      })
  }

  return (
    <main className="product-page">
      <div className="product-container">
        <nav className="product-breadcrumb" aria-label="Breadcrumb">
          <Link to="/">Home</Link>
          <span className="product-breadcrumb-separator">/</span>
          <Link to="/shop">Shop</Link>
          {category && (
            <>
              <span className="product-breadcrumb-separator">/</span>
              <span>{category.name}</span>
            </>
          )}
          {product && (
            <>
              <span className="product-breadcrumb-separator">/</span>
              <span aria-current="page">{product.name}</span>
            </>
          )}
        </nav>

        {loading ? (
          <div className="shop-status-box">
            <h3>Loading product details...</h3>
            <p>Please wait while we retrieve the product information.</p>
          </div>
        ) : error || !product ? (
          <div className="shop-status-box">
            <h3>Product not found</h3>
            <p>{error || 'The requested product could not be found.'}</p>
            <Link to="/shop" className="shop-retry-btn" style={{ display: 'inline-block', textDecoration: 'none', padding: '10px 16px', borderRadius: '8px' }}>
              Back to Shop
            </Link>
          </div>
        ) : (
          <>
            <div className="product-main-layout">
              {/* Image Gallery */}
              <div className="product-gallery">
                <div className="product-gallery-main">
                  <img
                    src={selectedImage || `https://picsum.photos/seed/${product.slug}/600/600`}
                    alt={product.name}
                    onError={(e) => {
                      ;(e.target as HTMLImageElement).src = `https://picsum.photos/seed/${product.slug}/600/600`
                    }}
                  />
                </div>
                {images.length > 1 && (
                  <div className="product-gallery-thumbs">
                    {images.map((img) => (
                      <button
                        key={img.id}
                        type="button"
                        className={`product-thumb-btn ${selectedImage === img.imageUrl ? 'active' : ''}`}
                        onClick={() => setSelectedImage(img.imageUrl)}
                      >
                        <img src={mediaUrl(img.imageUrl)} alt={img.altText || product.name} />
                      </button>
                    ))}
                  </div>
                )}
              </div>

              {/* Product Details */}
              <div className="product-details">
                <div className="product-meta-header">
                  {category && <span className="product-category-pill">{category.name}</span>}
                  <span className={`product-stock-pill ${product.stockQuantity <= 0 ? 'out-of-stock' : ''}`}>
                    {product.stockQuantity > 0 ? `In Stock (${product.stockQuantity})` : 'Out of Stock'}
                  </span>
                </div>

                <h1 className="product-title">{product.name}</h1>
                <p className="product-sku">SKU: {product.sku}</p>

                <p className="product-price-tag">${Number(product.price).toFixed(2)}</p>

                {product.description && (
                  <div className="product-desc-block">
                    <h3>Description</h3>
                    <p>{product.description}</p>
                  </div>
                )}

                <div className="product-actions-block">
                  <div className="quantity-selector">
                    <button
                      type="button"
                      className="quantity-btn"
                      onClick={() => handleQuantityChange(-1)}
                      disabled={quantity <= 1 || remainingStock <= 0}
                    >
                      -
                    </button>
                    <span className="quantity-value">{quantity}</span>
                    <button
                      type="button"
                      className="quantity-btn"
                      onClick={() => handleQuantityChange(1)}
                      disabled={quantity >= remainingStock || remainingStock <= 0}
                    >
                      +
                    </button>
                  </div>

                  <button
                    type="button"
                    className="add-cart-primary-btn"
                    disabled={remainingStock <= 0}
                    onClick={handleAddToCart}
                  >
                    {remainingStock > 0 ? 'Add to Cart' : 'Out of Stock'}
                  </button>
                </div>

                {addedMessage && (
                  <div className="success-message" style={{ marginTop: '10px' }}>
                    {addedMessage}
                  </div>
                )}

                {cartError && (
                  <div className="cart-error-message" style={{ marginTop: '10px', color: '#b91c1c' }}>
                    {cartError}
                  </div>
                )}
              </div>
            </div>

            {/* Specifications & Additional Info */}
            <section className="product-specs-section">
              <h2>Product Specifications</h2>
              <div className="specs-grid">
                <div className="spec-item">
                  <span className="spec-label">SKU</span>
                  <span className="spec-value">{product.sku}</span>
                </div>
                {(product.weightKg !== null && product.weightKg !== undefined) ||
                (product.weightLb !== null && product.weightLb !== undefined) ? (
                  <div className="spec-item">
                    <span className="spec-label">Weight</span>
                    <span className="spec-value">
                      {(product.weightKg ?? product.weightLb ?? 0)} kg / {(product.weightLb ?? (product.weightKg ? product.weightKg * 2.20462 : 0)).toFixed(2)} lbs
                    </span>
                  </div>
                ) : null}
                {(product.lengthCm || product.widthCm || product.heightCm) && (
                  <div className="spec-item">
                    <span className="spec-label">Dimensions (Metric)</span>
                    <span className="spec-value">
                      {product.lengthCm ?? '-'} × {product.widthCm ?? '-'} × {product.heightCm ?? '-'} cm
                    </span>
                  </div>
                )}
                {(product.lengthIn || product.widthIn || product.heightIn || product.lengthCm) && (
                  <div className="spec-item">
                    <span className="spec-label">Dimensions (Imperial)</span>
                    <span className="spec-value">
                      {product.lengthIn ?? (product.lengthCm ? (product.lengthCm / 2.54).toFixed(1) : '-')} ×{' '}
                      {product.widthIn ?? (product.widthCm ? (product.widthCm / 2.54).toFixed(1) : '-')} ×{' '}
                      {product.heightIn ?? (product.heightCm ? (product.heightCm / 2.54).toFixed(1) : '-')} in
                    </span>
                  </div>
                )}
                {product.brand && (
                  <div className="spec-item">
                    <span className="spec-label">Brand</span>
                    <span className="spec-value">{product.brand}</span>
                  </div>
                )}
                {product.rating !== null && product.rating !== undefined && (
                  <div className="spec-item">
                    <span className="spec-label">Customer Rating</span>
                    <span className="spec-value">⭐ {Number(product.rating).toFixed(1)} / 5.0</span>
                  </div>
                )}
                <div className="spec-item">
                  <span className="spec-label">Availability</span>
                  <span className="spec-value">{product.active ? 'Available' : 'Unavailable'}</span>
                </div>
              </div>
            </section>
          </>
        )}
      </div>
    </main>
  )
}
