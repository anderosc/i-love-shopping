import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { getCategories, getProductImages, getProducts } from '../../api/catalogApi'
import type { Category, Product, ProductImage } from '../../types/catalog'
import './ShopPage.css'

export default function ShopPage() {
  const [categories, setCategories] = useState<Category[]>([])
  const [products, setProducts] = useState<Product[]>([])
  const [images, setImages] = useState<Record<string, string>>({})
  const [selectedCategoryId, setSelectedCategoryId] = useState<number | null>(null)
  const [searchQuery, setSearchQuery] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const loadData = async () => {
    try {
      setLoading(true)
      setError(null)
      const [categoriesData, productsData, imagesData] = await Promise.all([
        getCategories(),
        getProducts(),
        getProductImages().catch(() => [] as ProductImage[]),
      ])

      setCategories(categoriesData)
      setProducts(productsData)

      const imageMap: Record<string, string> = {}
      for (const img of imagesData) {
        if (img.primaryImage || !imageMap[img.productId]) {
          imageMap[img.productId] = img.imageUrl
        }
      }
      setImages(imageMap)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load catalog data.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void loadData()
  }, [])

  const parentCategories = useMemo(() => {
    return categories.filter((c) => !c.parentId)
  }, [categories])

  const subCategoriesByParent = useMemo(() => {
    const map = new Map<number, Category[]>()
    for (const cat of categories) {
      if (cat.parentId) {
        const list = map.get(cat.parentId) || []
        list.push(cat)
        map.set(cat.parentId, list)
      }
    }
    return map
  }, [categories])

  const categoryCounts = useMemo(() => {
    const directCounts: Record<number, number> = {}
    for (const product of products) {
      directCounts[product.categoryId] = (directCounts[product.categoryId] || 0) + 1
    }

    const totalCounts: Record<number, number> = { ...directCounts }
    for (const parent of parentCategories) {
      const subs = subCategoriesByParent.get(parent.id) || []
      let total = directCounts[parent.id] || 0
      for (const sub of subs) {
        total += directCounts[sub.id] || 0
      }
      totalCounts[parent.id] = total
    }
    return totalCounts
  }, [products, parentCategories, subCategoriesByParent])

  const selectedCategoryIds = useMemo(() => {
    if (selectedCategoryId === null) return null
    const subCategories = subCategoriesByParent.get(selectedCategoryId) || []
    const ids = new Set<number>([selectedCategoryId, ...subCategories.map((s) => s.id)])
    return ids
  }, [selectedCategoryId, subCategoriesByParent])

  const filteredProducts = useMemo(() => {
    return products.filter((product) => {
      const matchesCategory = selectedCategoryIds ? selectedCategoryIds.has(product.categoryId) : true
      const matchesSearch = searchQuery
        ? product.name.toLowerCase().includes(searchQuery.toLowerCase()) ||
          product.description?.toLowerCase().includes(searchQuery.toLowerCase())
        : true
      return matchesCategory && matchesSearch
    })
  }, [products, selectedCategoryIds, searchQuery])

  const selectedCategoryName = useMemo(() => {
    if (selectedCategoryId === null) return 'All Products'
    return categories.find((c) => c.id === selectedCategoryId)?.name || 'Products'
  }, [categories, selectedCategoryId])

  const categoryMap = useMemo(() => {
    const map = new Map<number, string>()
    for (const cat of categories) {
      map.set(cat.id, cat.name)
    }
    return map
  }, [categories])

  return (
    <main className="shop-page">
      <div className="shop-container">
        <header className="shop-header">
          <p className="shop-kicker">Explore Catalog</p>
          <h1>Shop</h1>
        </header>

        {loading ? (
          <div className="shop-status-box">
            <h3>Loading catalog...</h3>
            <p>Please wait while we retrieve the latest products.</p>
          </div>
        ) : error ? (
          <div className="shop-status-box">
            <h3>Something went wrong</h3>
            <p>{error}</p>
            <button type="button" className="shop-retry-btn" onClick={() => void loadData()}>
              Try again
            </button>
          </div>
        ) : (
          <div className="shop-layout">
            {/* Category Sidebar (Left) */}
            <aside className="category-sidebar" aria-label="Product categories">
              <h2 className="sidebar-title">Categories</h2>
              <ul className="category-list">
                <li>
                  <button
                    type="button"
                    className={`category-item-btn ${selectedCategoryId === null ? 'active' : ''}`}
                    onClick={() => setSelectedCategoryId(null)}
                  >
                    <span>All Categories</span>
                    <span className="category-count">{products.length}</span>
                  </button>
                </li>
                {parentCategories.map((parent) => {
                  const subs = subCategoriesByParent.get(parent.id) || []
                  const isParentActive = selectedCategoryId === parent.id

                  return (
                    <li key={parent.id}>
                      <button
                        type="button"
                        className={`category-item-btn ${isParentActive ? 'active' : ''}`}
                        onClick={() => setSelectedCategoryId(parent.id)}
                      >
                        <span>{parent.name}</span>
                        <span className="category-count">{categoryCounts[parent.id] || 0}</span>
                      </button>

                      {subs.length > 0 && (
                        <ul className="category-sub-list">
                          {subs.map((sub) => (
                            <li key={sub.id}>
                              <button
                                type="button"
                                className={`category-sub-btn ${selectedCategoryId === sub.id ? 'active' : ''}`}
                                onClick={() => setSelectedCategoryId(sub.id)}
                              >
                                <span>{sub.name}</span>
                                <span className="category-count">{categoryCounts[sub.id] || 0}</span>
                              </button>
                            </li>
                          ))}
                        </ul>
                      )}
                    </li>
                  )
                })}
              </ul>
            </aside>

            {/* Products Section (Right) */}
            <section className="products-section" aria-label="Products">
              <div className="products-toolbar">
                <div className="products-title-group">
                  <h2>{selectedCategoryName}</h2>
                  <span className="products-count">({filteredProducts.length} items)</span>
                </div>
                <input
                  type="search"
                  placeholder="Search products..."
                  className="products-search-input"
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                />
              </div>

              {filteredProducts.length === 0 ? (
                <div className="shop-status-box">
                  <h3>No products found</h3>
                  <p>Try selecting a different category or adjusting your search criteria.</p>
                </div>
              ) : (
                <div className="products-grid">
                  {filteredProducts.map((product) => {
                    const imageUrl = images[product.id] || `https://picsum.photos/seed/${product.slug}/600/600`
                    const categoryName = categoryMap.get(product.categoryId) || 'Product'

                    return (
                      <article key={product.id} className="product-card">
                        <Link to={`/products/${product.id}`} className="product-image-wrap">
                          <img
                            src={imageUrl}
                            alt={product.name}
                            className="product-image"
                            loading="lazy"
                            onError={(e) => {
                              ;(e.target as HTMLImageElement).src = `https://picsum.photos/seed/${product.slug}/600/600`
                            }}
                          />
                          <span
                            className={`product-stock-badge ${product.stockQuantity <= 0 ? 'out-of-stock' : ''}`}
                          >
                            {product.stockQuantity > 0 ? `In Stock (${product.stockQuantity})` : 'Out of Stock'}
                          </span>
                        </Link>

                        <div className="product-info">
                          <span className="product-category-tag">{categoryName}</span>
                          <h3 className="product-name">
                            <Link to={`/products/${product.id}`} style={{ color: 'inherit', textDecoration: 'none' }}>
                              {product.name}
                            </Link>
                          </h3>
                          {product.description && (
                            <p className="product-description">{product.description}</p>
                          )}
                          <div className="product-footer">
                            <span className="product-price">
                              ${Number(product.price).toFixed(2)}
                            </span>
                            <Link
                              to={`/products/${product.id}`}
                              className="add-to-cart-btn"
                              style={{ textDecoration: 'none', display: 'inline-block' }}
                            >
                              View details
                            </Link>
                          </div>
                        </div>
                      </article>
                    )
                  })}
                </div>
              )}
            </section>
          </div>
        )}
      </div>
    </main>
  )
}
