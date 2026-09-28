import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { getCategories, getProductImages, getProducts } from '../../api/catalogApi'
import { mediaUrl, PRODUCT_PLACEHOLDER_IMAGE } from '../../config/apiconfig'
import { useAuth } from '../../context/useAuth'
import type { Category, Product, ProductImage } from '../../types/catalog'
import './homepage.css'

function HomePage() {
  const { isAuthenticated, checkingUser, userError, userName, checkUser } = useAuth()
  const [categories, setCategories] = useState<Category[]>([])
  const [products, setProducts] = useState<Product[]>([])
  const [images, setImages] = useState<Record<number, string>>({})
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    const loadHomeData = async () => {
      try {
        setLoading(true)
        setError(null)

        const [categoryData, productData, imageData] = await Promise.all([
          getCategories().catch(() => [] as Category[]),
          getProducts({ sortBy: 'rating', sortDirection: 'desc' }).catch(() => [] as Product[]),
          getProductImages().catch(() => [] as ProductImage[]),
        ])

        setCategories(categoryData.filter((category) => category.active))
        const activeProducts = productData.filter((product) => product.active)
        setProducts(activeProducts)

        const imageMap: Record<number, string> = {}
        for (const image of imageData) {
          if (image.primaryImage || !imageMap[image.productId]) {
            imageMap[image.productId] = mediaUrl(image.mediumUrl || image.imageUrl) || ''
          }
        }
        setImages(imageMap)
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Could not load the home page.')
      } finally {
        setLoading(false)
      }
    }

    void loadHomeData()
  }, [])

  const featuredProducts = useMemo(() => products.slice(0, 4), [products])

  const collectionCards = useMemo(() => {
    const topLevelCategories = categories.filter((category) => !category.parentId).slice(0, 4)
    return topLevelCategories.map((category) => {
      const categoryIds = new Set([
        category.id,
        ...categories.filter((candidate) => candidate.parentId === category.id).map((candidate) => candidate.id),
      ])
      const categoryProducts = products.filter((product) => categoryIds.has(product.categoryId))
      const spotlight = categoryProducts.slice(0, 3)
      return {
        category,
        productCount: categoryProducts.length,
        spotlight,
      }
    })
  }, [categories, products])

  const heroProduct = featuredProducts[0] ?? null

  const productImage = (product: Product) => images[product.id] || PRODUCT_PLACEHOLDER_IMAGE

  return (
    <main className="home-page">
      <div className="home-shell">
        <section className="home-hero">
          <div className="home-hero-copy">
            <p className="home-kicker">Featured now</p>
            <h1>{isAuthenticated ? 'Welcome back to your next find' : 'Home for standout products and curated collections'}</h1>
            <p>
              Browse editor-picked products, jump into category collections, and head straight to the pieces shoppers are rating highest.
            </p>
            <div className="home-hero-actions">
              <Link to="/shop" className="home-primary-link">
                Explore the shop
              </Link>
              {heroProduct && (
                <Link to={`/products/${heroProduct.slug}`} className="home-secondary-link">
                  View featured pick
                </Link>
              )}
            </div>

            {isAuthenticated && (
              <div className="home-account-panel">
                <div>
                  <strong>Your account</strong>
                  <p>Use your profile and order history while you browse today&apos;s highlights.</p>
                </div>
                <button type="button" className="check-user-button" onClick={checkUser} disabled={checkingUser}>
                  {checkingUser ? 'Checking...' : 'Check my user name'}
                </button>
                {userName && <p className="user-result">{userName}</p>}
                {userError && <p className="user-error">{userError}</p>}
              </div>
            )}
          </div>

          <div className="home-hero-highlight">
            {heroProduct ? (
              <Link to={`/products/${heroProduct.slug}`} className="hero-product-card">
                <img src={productImage(heroProduct)} alt={heroProduct.name} />
                <div className="hero-product-overlay">
                  <span>Top rated</span>
                  <strong>{heroProduct.name}</strong>
                  <p>{heroProduct.brand || 'Featured product'}</p>
                  <div>
                    <span>⭐ {Number(heroProduct.rating ?? 0).toFixed(1)}</span>
                    <span>${Number(heroProduct.price).toFixed(2)}</span>
                  </div>
                </div>
              </Link>
            ) : (
              <div className="hero-product-card hero-product-card-empty">
                <div className="hero-product-overlay">
                  <strong>Fresh collections are on the way</strong>
                  <p>Add catalog products to see homepage highlights here.</p>
                </div>
              </div>
            )}
          </div>
        </section>

        <section className="home-section">
          <div className="home-section-header">
            <div>
              <p className="home-kicker">Featured products</p>
              <h2>Top picks this week</h2>
            </div>
            <Link to="/shop" className="home-text-link">
              View all products
            </Link>
          </div>

          {loading ? (
            <div className="home-empty-state">Loading featured products...</div>
          ) : error ? (
            <div className="home-empty-state">{error}</div>
          ) : featuredProducts.length === 0 ? (
            <div className="home-empty-state">No featured products are available yet.</div>
          ) : (
            <div className="featured-grid">
              {featuredProducts.map((product) => (
                <Link key={product.id} to={`/products/${product.slug}`} className="featured-card">
                  <div className="featured-card-media">
                    <img src={productImage(product)} alt={product.name} />
                  </div>
                  <div className="featured-card-body">
                    <div className="featured-card-meta">
                      <span>{product.brand || 'Collection pick'}</span>
                      <span>⭐ {Number(product.rating ?? 0).toFixed(1)}</span>
                    </div>
                    <h3>{product.name}</h3>
                    <p>{product.description || 'A standout product from the current catalog.'}</p>
                    <strong>${Number(product.price).toFixed(2)}</strong>
                  </div>
                </Link>
              ))}
            </div>
          )}
        </section>

        <section className="home-section">
          <div className="home-section-header">
            <div>
              <p className="home-kicker">Collections</p>
              <h2>Browse by collection</h2>
            </div>
            <Link to="/shop" className="home-text-link">
              Open catalog
            </Link>
          </div>

          {loading ? (
            <div className="home-empty-state">Loading collections...</div>
          ) : collectionCards.length === 0 ? (
            <div className="home-empty-state">No collections are available yet.</div>
          ) : (
            <div className="collection-grid">
              {collectionCards.map(({ category, productCount, spotlight }) => (
                <article key={category.id} className="collection-card">
                  <div className="collection-card-head">
                    <span className="collection-badge">{productCount} items</span>
                    <h3>{category.name}</h3>
                    <p>{category.description || `Discover products in ${category.name}.`}</p>
                  </div>
                  <div className="collection-spotlight-list">
                    {spotlight.length > 0 ? (
                      spotlight.map((product) => (
                        <Link key={product.id} to={`/products/${product.slug}`} className="collection-spotlight-item">
                          <img src={productImage(product)} alt={product.name} />
                          <div>
                            <strong>{product.name}</strong>
                            <span>${Number(product.price).toFixed(2)}</span>
                          </div>
                        </Link>
                      ))
                    ) : (
                      <div className="collection-empty-copy">Products from this collection will appear here.</div>
                    )}
                  </div>
                  <Link to="/shop" className="home-text-link">
                    Shop collection
                  </Link>
                </article>
              ))}
            </div>
          )}
        </section>
      </div>
    </main>
  )
}

export default HomePage
