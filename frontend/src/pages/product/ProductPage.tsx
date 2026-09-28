import { useEffect, useMemo, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { getCategories, getProductById, getProductBySlug, getProductImages, getProductImagesByProductId, getProductReviews, getProducts, markReviewHelpful, submitProductReview } from '../../api/catalogApi'
import { mediaUrl, PRODUCT_PLACEHOLDER_IMAGE } from '../../config/apiconfig'
import { useAuth } from '../../context/useAuth'
import { useCart } from '../../context/useCart'
import type { Category, Product, ProductImage, Review } from '../../types/catalog'
import { usePageTitle } from '../../utils/pageTitle'
import './ProductPage.css'

export default function ProductPage() {
  const { id } = useParams<{ id: string }>()
  const { token, isAuthenticated, authReady } = useAuth()
  const { cart, addItem } = useCart()
  const [product, setProduct] = useState<Product | null>(null)
  usePageTitle(product?.name)
  const [category, setCategory] = useState<Category | null>(null)
  const [images, setImages] = useState<ProductImage[]>([])
  const [reviews, setReviews] = useState<Review[]>([])
  const [relatedProducts, setRelatedProducts] = useState<Product[]>([])
  const [relatedImages, setRelatedImages] = useState<Record<number, string>>({})
  const [averageRating, setAverageRating] = useState<number | null>(null)
  const [reviewCount, setReviewCount] = useState(0)
  const [canReview, setCanReview] = useState(false)
  const [reviewRating, setReviewRating] = useState(5)
  const [reviewBody, setReviewBody] = useState('')
  const [reviewerName, setReviewerName] = useState('')
  const [reviewSubmitting, setReviewSubmitting] = useState(false)
  const [reviewError, setReviewError] = useState<string | null>(null)
  const [reviewMessage, setReviewMessage] = useState<string | null>(null)
  const [helpfulVoteId, setHelpfulVoteId] = useState<number | null>(null)
  const [selectedImage, setSelectedImage] = useState<string>('')
  const [quantity, setQuantity] = useState(1)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [addedMessage, setAddedMessage] = useState<string | null>(null)
  const [cartError, setCartError] = useState<string | null>(null)
  const [addingToCart, setAddingToCart] = useState(false)

  const reviewSummary = useMemo(() => {
    if (reviewCount <= 0 || averageRating === null) {
      return 'No reviews yet'
    }

    return `${averageRating.toFixed(1)} / 5.0 from ${reviewCount} review${reviewCount === 1 ? '' : 's'}`
  }, [averageRating, reviewCount])

  const productCardImage = (candidate: Product) =>
    relatedImages[candidate.id] || PRODUCT_PLACEHOLDER_IMAGE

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

        const [categoriesData, imagesData, allImagesData, categoryProducts] = await Promise.all([
          getCategories().catch(() => [] as Category[]),
          getProductImagesByProductId(prod.id).catch(() => [] as ProductImage[]),
          getProductImages().catch(() => [] as ProductImage[]),
          getProducts({ categoryId: prod.categoryId, sortBy: 'rating', sortDirection: 'desc' }).catch(() => [] as Product[]),
        ])
        const reviewsData = await getProductReviews(prod.id, token).catch(() => null)

        const matchedCategory = categoriesData.find((c) => c.id === prod.categoryId) || null
        setCategory(matchedCategory)
        setImages(imagesData)
        setReviews(reviewsData?.reviews ?? [])
        setAverageRating(reviewsData?.averageRating ?? Number(prod.rating ?? 0))
        setReviewCount(reviewsData?.reviewCount ?? 0)
        setCanReview(Boolean(reviewsData?.canReview))
        setReviewRating(5)
        setReviewBody('')
        setReviewerName('')
        setReviewError(null)
        setReviewMessage(null)

        const relatedCandidates = categoryProducts
          .filter((candidate) => candidate.id !== prod.id && candidate.active)
          .filter((candidate, index, array) => array.findIndex((item) => item.id === candidate.id) === index)
          .sort((left, right) => Number(right.rating ?? 0) - Number(left.rating ?? 0) || Number(left.price) - Number(right.price))
          .slice(0, 4)
        setRelatedProducts(relatedCandidates)

        const relatedImageMap: Record<number, string> = {}
        for (const image of allImagesData) {
          if ((image.primaryImage || !relatedImageMap[image.productId]) && relatedCandidates.some((productItem) => productItem.id === image.productId)) {
            relatedImageMap[image.productId] = mediaUrl(image.mediumUrl || image.imageUrl) || ''
          }
        }
        setRelatedImages(relatedImageMap)

        const defaultImg =
          mediaUrl(imagesData.find((img) => img.primaryImage)?.largeUrl || imagesData.find((img) => img.primaryImage)?.imageUrl) ||
          mediaUrl(imagesData[0]?.largeUrl || imagesData[0]?.imageUrl) ||
          PRODUCT_PLACEHOLDER_IMAGE
        setSelectedImage(defaultImg)
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Failed to load product.')
      } finally {
        setLoading(false)
      }
    }

    void loadProduct()
  }, [id])

  useEffect(() => {
    if (!product || !authReady) {
      return
    }

    if (!isAuthenticated) {
      setCanReview(false)
      return
    }

    void getProductReviews(product.id, token)
      .then((data) => {
        setReviews(data.reviews)
        setAverageRating(data.averageRating)
        setReviewCount(data.reviewCount)
        setCanReview(data.canReview)
      })
      .catch(() => {
        setCanReview(false)
      })
  }, [authReady, isAuthenticated, product, token])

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
    if (!product || remainingStock <= 0 || addingToCart) return
    setAddingToCart(true)
    setCartError(null)
    addItem(product.id, quantity)
      .then(() => {
        setAddedMessage(`Added ${quantity} item(s) to cart!`)
        setTimeout(() => setAddedMessage(null), 3000)
      })
      .catch((err) => {
        setCartError(err instanceof Error ? err.message : 'Could not add the item to the cart.')
      })
      .finally(() => {
        setAddingToCart(false)
      })
  }

    const handleReviewSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
      event.preventDefault()
      if (!product) return

      setReviewSubmitting(true)
      setReviewError(null)
      setReviewMessage(null)

      try {
        const createdReview = await submitProductReview(token, product.id, {
          rating: reviewRating,
          body: reviewBody,
          reviewerName: reviewerName.trim(),
        })
        setReviews((current) => [createdReview, ...current])
        setCanReview(false)
        setReviewBody('')
        setReviewerName('')
        setReviewRating(5)
        setReviewMessage('Your review has been received and is pending moderation.')
        const refreshed = await getProductReviews(product.id, token)
        setAverageRating(refreshed.averageRating)
        setReviewCount(refreshed.reviewCount)
        setReviews(refreshed.reviews)
        setCanReview(refreshed.canReview)
      } catch (err) {
        setReviewError(err instanceof Error ? err.message : 'Could not submit the review.')
      } finally {
        setReviewSubmitting(false)
      }
    }

    const handleHelpfulVote = async (review: Review) => {
      if (!product || review.helpfulByCurrentUser) return
      setHelpfulVoteId(review.id)
      try {
        const updated = await markReviewHelpful(token, product.id, review.id)
        setReviews((current) => current.map((item) => (item.id === updated.id ? updated : item)).sort((left, right) => right.helpfulVotes - left.helpfulVotes || new Date(right.createdAt).getTime() - new Date(left.createdAt).getTime()))
      } catch (err) {
        setReviewError(err instanceof Error ? err.message : 'Could not update the helpful vote.')
      } finally {
        setHelpfulVoteId(null)
      }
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
                    src={selectedImage || PRODUCT_PLACEHOLDER_IMAGE}
                    alt={product.name}
                    onError={(e) => {
                      ;(e.target as HTMLImageElement).src = PRODUCT_PLACEHOLDER_IMAGE
                    }}
                  />
                </div>
                {images.length > 1 && (
                  <div className="product-gallery-thumbs">
                    {images.map((img) => (
                      <button
                        key={img.id}
                        type="button"
                        className={`product-thumb-btn ${selectedImage === (mediaUrl(img.largeUrl || img.imageUrl) || img.imageUrl) ? 'active' : ''}`}
                        onClick={() => setSelectedImage(mediaUrl(img.largeUrl || img.imageUrl) || img.imageUrl)}
                      >
                        <img src={mediaUrl(img.thumbnailUrl || img.imageUrl)} alt={img.altText || product.name} />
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
                      disabled={addingToCart || quantity <= 1 || remainingStock <= 0}
                    >
                      -
                    </button>
                    <span className="quantity-value">{quantity}</span>
                    <button
                      type="button"
                      className="quantity-btn"
                      onClick={() => handleQuantityChange(1)}
                      disabled={addingToCart || quantity >= remainingStock || remainingStock <= 0}
                    >
                      +
                    </button>
                  </div>

                  <button
                    type="button"
                    className="add-cart-primary-btn"
                    disabled={addingToCart || remainingStock <= 0}
                    onClick={handleAddToCart}
                  >
                    {addingToCart ? 'Adding...' : remainingStock > 0 ? 'Add to Cart' : cartQuantityForProduct > 0 ? 'Cart Full' : 'Out of Stock'}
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
                    <span className="spec-value">⭐ {reviewSummary}</span>
                  </div>
                )}
                <div className="spec-item">
                  <span className="spec-label">Availability</span>
                  <span className="spec-value">{product.active ? 'Available' : 'Unavailable'}</span>
                </div>
              </div>
            </section>

            <section className="product-reviews-section">
              <div className="product-reviews-header">
                <div>
                  <h2>Reviews</h2>
                  <p>{reviewSummary}</p>
                </div>
                <span className="product-reviews-badge">{reviewCount} total</span>
              </div>

              {authReady && isAuthenticated && canReview && (
                <form className="product-review-form" onSubmit={handleReviewSubmit}>
                  <h3>Write a review</h3>
                  <label>
                    Rating
                    <select value={reviewRating} onChange={(event) => setReviewRating(Number(event.target.value))}>
                      {[5, 4, 3, 2, 1].map((value) => (
                        <option key={value} value={value}>
                          {value} star{value === 1 ? '' : 's'}
                        </option>
                      ))}
                    </select>
                  </label>
                  <label>
                    Name (optional)
                    <input
                      type="text"
                      value={reviewerName}
                      onChange={(event) => setReviewerName(event.target.value)}
                      maxLength={120}
                      placeholder="Anonymous"
                    />
                  </label>
                  <label>
                    Review text
                    <textarea
                      value={reviewBody}
                      onChange={(event) => setReviewBody(event.target.value)}
                      rows={5}
                      maxLength={2000}
                      placeholder="Tell other shoppers about fit, quality, delivery, or anything else helpful."
                    />
                  </label>
                  <button type="submit" className="add-cart-primary-btn" disabled={reviewSubmitting || !reviewBody.trim()}>
                    {reviewSubmitting ? 'Posting review...' : 'Submit review'}
                  </button>
                  {reviewError && <div className="cart-error-message">{reviewError}</div>}
                  {reviewMessage && <div className="success-message">{reviewMessage}</div>}
                </form>
              )}

              {authReady && isAuthenticated && !canReview && (
                <div className="product-review-note">
                  You can leave a review after purchasing this product.
                </div>
              )}

              {!isAuthenticated && (
                <div className="product-review-note">
                  Sign in to submit a review. Reviews are still visible below.
                </div>
              )}

              <div className="product-review-list">
                {reviews.length === 0 ? (
                  <div className="product-review-empty">No reviews yet.</div>
                ) : (
                  reviews.map((review) => (
                    <article key={review.id} className="product-review-card">
                      <div className="product-review-card-header">
                        <div>
                          <strong>{review.reviewerName}</strong>
                          <div className="product-review-stars">{'⭐'.repeat(review.rating)}</div>
                        </div>
                        <span>{new Date(review.createdAt).toLocaleDateString()}</span>
                      </div>
                      <p>{review.body}</p>
                      <button
                        type="button"
                        className="product-review-helpful-btn"
                        onClick={() => void handleHelpfulVote(review)}
                        disabled={!token || review.helpfulByCurrentUser || helpfulVoteId === review.id}
                        aria-pressed={review.helpfulByCurrentUser}
                        title={!token ? 'Log in to vote' : review.helpfulByCurrentUser ? 'You marked this review as helpful' : undefined}
                      >
                        {review.helpfulByCurrentUser ? 'Marked helpful' : 'Helpful'} {review.helpfulVotes > 0 ? `(${review.helpfulVotes})` : ''}
                      </button>
                    </article>
                  ))
                )}
              </div>
            </section>

            <section className="product-related-section">
              <div className="product-related-header">
                <div>
                  <h2>Related and Recommended</h2>
                  <p>More products selected from the same collection.</p>
                </div>
                <Link to="/shop" className="product-related-link">
                  Browse all products
                </Link>
              </div>

              {relatedProducts.length === 0 ? (
                <div className="product-related-empty">
                  Recommendations will appear here as the catalog grows.
                </div>
              ) : (
                <div className="product-related-grid">
                  {relatedProducts.map((candidate) => (
                    <article key={candidate.id} className="product-related-card">
                      <Link to={`/products/${candidate.slug}`} className="product-related-image-link">
                        <img
                          src={productCardImage(candidate)}
                          alt={candidate.name}
                          onError={(event) => {
                            ;(event.target as HTMLImageElement).src = PRODUCT_PLACEHOLDER_IMAGE
                          }}
                        />
                      </Link>
                      <div className="product-related-body">
                        <div className="product-related-meta">
                          <span>{candidate.brand || 'Recommended pick'}</span>
                          <span>⭐ {Number(candidate.rating ?? 0).toFixed(1)}</span>
                        </div>
                        <h3>
                          <Link to={`/products/${candidate.slug}`}>{candidate.name}</Link>
                        </h3>
                        <p>{candidate.description || 'Explore another strong match from this catalog.'}</p>
                        <div className="product-related-footer">
                          <strong>${Number(candidate.price).toFixed(2)}</strong>
                          <Link to={`/products/${candidate.slug}`} className="product-related-cta">
                            View product
                          </Link>
                        </div>
                      </div>
                    </article>
                  ))}
                </div>
              )}
            </section>
          </>
        )}
      </div>
    </main>
  )
}
