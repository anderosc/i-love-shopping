import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { getBrands, getCategories, getProductImages, getProducts } from '../../api/catalogApi'
import { mediaUrl } from '../../config/apiconfig'
import { useCart } from '../../context/useCart'
import type { Brand, Category, Product, ProductImage } from '../../types/catalog'
import './ShopPage.css'

export default function ShopPage() {
  const { cart, addItem } = useCart()
  const productsPerPage = 8
  const [categories, setCategories] = useState<Category[]>([])
  const [brands, setBrands] = useState<Brand[]>([])
  const [products, setProducts] = useState<Product[]>([])
  const [images, setImages] = useState<Record<string, string>>({})
  const [selectedCategoryId, setSelectedCategoryId] = useState<number | null>(null)
  const [expandedCategoryIds, setExpandedCategoryIds] = useState<Set<number>>(new Set())
  const [searchQuery, setSearchQuery] = useState('')
  const [selectedBrand, setSelectedBrand] = useState<string>('')
  const [minPrice, setMinPrice] = useState<string>('')
  const [maxPrice, setMaxPrice] = useState<string>('')
  const [inStockOnly, setInStockOnly] = useState<boolean>(false)
  const [sortBy, setSortBy] = useState<string>('relevance')
  const [currentPage, setCurrentPage] = useState(1)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [addingProductId, setAddingProductId] = useState<number | null>(null)
  const [addedProductId, setAddedProductId] = useState<number | null>(null)
  const [cartErrorByProductId, setCartErrorByProductId] = useState<Record<number, string>>({})

  const handleAddToCart = async (product: Product) => {
    setAddingProductId(product.id)
    setCartErrorByProductId((current) => {
      const { [product.id]: _removed, ...rest } = current
      return rest
    })
    try {
      await addItem(product.id, 1)
      setAddedProductId(product.id)
      setTimeout(() => setAddedProductId((current) => (current === product.id ? null : current)), 2000)
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Could not add the item to the cart.'
      setCartErrorByProductId((current) => ({ ...current, [product.id]: message }))
      setTimeout(() => {
        setCartErrorByProductId((current) => {
          const { [product.id]: _removed, ...rest } = current
          return rest
        })
      }, 4000)
    } finally {
      setAddingProductId(null)
    }
  }

  const loadData = async () => {
    try {
      setLoading(true)
      setError(null)

      let sortParam = 'relevance'
      let sortDir = 'asc'
      if (sortBy === 'price-low') {
        sortParam = 'price'
        sortDir = 'asc'
      } else if (sortBy === 'price-high') {
        sortParam = 'price'
        sortDir = 'desc'
      } else if (sortBy === 'rating') {
        sortParam = 'rating'
        sortDir = 'desc'
      } else if (sortBy === 'newest') {
        sortParam = 'newest'
        sortDir = 'desc'
      }

      const [categoriesData, brandsData, productsData, imagesData] = await Promise.all([
        getCategories(),
        getBrands(),
        getProducts({
          query: searchQuery || undefined,
          categoryId: selectedCategoryId || undefined,
          brand: selectedBrand || undefined,
          minPrice: minPrice ? Number(minPrice) : undefined,
          maxPrice: maxPrice ? Number(maxPrice) : undefined,
          inStock: inStockOnly || undefined,
          sortBy: sortParam || undefined,
          sortDirection: sortDir,
        }),
        getProductImages().catch(() => [] as ProductImage[]),
      ])

      setCategories(categoriesData)
      setBrands(brandsData)
      setProducts(productsData)

      const imageMap: Record<string, string> = {}
      for (const img of imagesData) {
        if (img.primaryImage || !imageMap[img.productId]) {
          imageMap[img.productId] = mediaUrl(img.mediumUrl || img.imageUrl) || ''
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
    const timer = setTimeout(() => {
      void loadData()
    }, 200)
    return () => clearTimeout(timer)
  }, [selectedCategoryId, searchQuery, selectedBrand, minPrice, maxPrice, inStockOnly, sortBy])

  useEffect(() => {
    setCurrentPage(1)
  }, [selectedCategoryId, searchQuery, selectedBrand, minPrice, maxPrice, inStockOnly, sortBy])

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

  const totalPages = Math.max(1, Math.ceil(products.length / productsPerPage))

  const paginatedProducts = useMemo(() => {
    const startIndex = (currentPage - 1) * productsPerPage
    return products.slice(startIndex, startIndex + productsPerPage)
  }, [currentPage, products])

  const visibleResultStart = products.length === 0 ? 0 : (currentPage - 1) * productsPerPage + 1
  const visibleResultEnd = Math.min(currentPage * productsPerPage, products.length)

  const pageNumbers = useMemo(() => {
    return Array.from({ length: totalPages }, (_, index) => index + 1)
  }, [totalPages])

  const cartQuantityByProductId = useMemo(() => {
    const quantities = new Map<number, number>()
    for (const item of cart.items) {
      quantities.set(item.productId, item.quantity)
    }
    return quantities
  }, [cart.items])

  const clearFilters = () => {
    setSelectedCategoryId(null)
    setSearchQuery('')
    setSelectedBrand('')
    setMinPrice('')
    setMaxPrice('')
    setInStockOnly(false)
    setSortBy('relevance')
  }

  const selectParentCategory = (categoryId: number) => {
    setSelectedCategoryId(categoryId)
    setExpandedCategoryIds((current) => {
      const next = new Set(current)
      if (next.has(categoryId)) {
        next.delete(categoryId)
      } else {
        next.add(categoryId)
      }
      return next
    })
  }

  return (
    <main className="shop-page">
      <div className="shop-container">
        <header className="shop-header">
          <p className="shop-kicker">Explore Catalog</p>
          <h1>Shop</h1>
        </header>

        <div className="shop-layout">
          {/* Faceted Sidebar (Left) */}
          <aside className="category-sidebar" aria-label="Product filters and categories">
            <div className="sidebar-header-row">
              <h2 className="sidebar-title">Filters</h2>
              <button type="button" className="clear-filters-btn" onClick={clearFilters}>
                Reset
              </button>
            </div>

            {/* Category Filter */}
            <div className="filter-group">
              <h3 className="filter-group-title">Categories</h3>
              <ul className="category-list">
                <li>
                  <button
                    type="button"
                    className={`category-item-btn ${selectedCategoryId === null ? 'active' : ''}`}
                    onClick={() => setSelectedCategoryId(null)}
                  >
                    <span>All Categories</span>
                  </button>
                </li>
                {parentCategories.map((parent) => {
                  const subs = subCategoriesByParent.get(parent.id) || []
                  const isParentActive = selectedCategoryId === parent.id
                  const isExpanded = expandedCategoryIds.has(parent.id)

                  return (
                    <li key={parent.id}>
                      <button
                        type="button"
                        className={`category-item-btn ${isParentActive ? 'active' : ''}`}
                        onClick={() => selectParentCategory(parent.id)}
                        aria-expanded={subs.length > 0 ? isExpanded : undefined}
                      >
                        <span>{parent.name}</span>
                        {subs.length > 0 && (
                          <span className="category-expand-icon" aria-hidden="true">
                            {isExpanded ? '−' : '+'}
                          </span>
                        )}
                      </button>

                      {subs.length > 0 && isExpanded && (
                        <ul className="category-sub-list">
                          {subs.map((sub) => (
                            <li key={sub.id}>
                              <button
                                type="button"
                                className={`category-sub-btn ${selectedCategoryId === sub.id ? 'active' : ''}`}
                                onClick={() => setSelectedCategoryId(sub.id)}
                              >
                                <span>{sub.name}</span>
                              </button>
                            </li>
                          ))}
                        </ul>
                      )}
                    </li>
                  )
                })}
              </ul>
            </div>

            {/* Price Range Filter */}
            <div className="filter-group">
              <h3 className="filter-group-title">Price Range ($)</h3>
              <div className="price-range-inputs">
                <input
                  type="number"
                  placeholder="Min"
                  value={minPrice}
                  onChange={(e) => setMinPrice(e.target.value)}
                  className="price-input"
                  min="0"
                />
                <span>-</span>
                <input
                  type="number"
                  placeholder="Max"
                  value={maxPrice}
                  onChange={(e) => setMaxPrice(e.target.value)}
                  className="price-input"
                  min="0"
                />
              </div>
            </div>

            {/* Brand Filter */}
            <div className="filter-group">
              <h3 className="filter-group-title">Brand</h3>
              <select
                value={selectedBrand}
                onChange={(e) => setSelectedBrand(e.target.value)}
                className="filter-select"
              >
                <option value="">All Brands</option>
                {brands.map((brand) => (
                  <option key={brand.id} value={brand.name}>
                    {brand.name}
                  </option>
                ))}
              </select>
            </div>

            {/* In Stock Filter */}
            <div className="filter-group">
              <label className="checkbox-label">
                <input
                  type="checkbox"
                  checked={inStockOnly}
                  onChange={(e) => setInStockOnly(e.target.checked)}
                />
                <span>In Stock Only</span>
              </label>
            </div>
          </aside>

          {/* Products Section (Right) */}
          <section className="products-section" aria-label="Products">
            <div className="products-toolbar">
              <div className="products-title-group">
                <h2>{selectedCategoryName}</h2>
                <span className="products-count">({products.length} items)</span>
              </div>

              <div className="products-toolbar-actions">
                <input
                  type="search"
                  placeholder="Search products..."
                  className="products-search-input"
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                />

                <select
                  className="sort-select"
                  value={sortBy}
                  onChange={(e) => setSortBy(e.target.value)}
                  aria-label="Sort products"
                >
                  <option value="relevance">Sort: Relevance</option>
                  <option value="price-low">Price: Low to High</option>
                  <option value="price-high">Price: High to Low</option>
                  <option value="rating">Rating: Highest First</option>
                  <option value="newest">Newest Arrivals</option>
                </select>
              </div>
            </div>

            {!loading && !error && products.length > 0 && (
              <p className="products-results-copy">
                Showing {visibleResultStart}-{visibleResultEnd} of {products.length} result{products.length === 1 ? '' : 's'}
                {searchQuery.trim() ? ` for "${searchQuery.trim()}"` : ''}.
              </p>
            )}

            {loading ? (
              <div className="shop-status-box">
                <h3>Loading products...</h3>
                <p>Applying filters and retrieving results.</p>
              </div>
            ) : error ? (
              <div className="shop-status-box">
                <h3>Something went wrong</h3>
                <p>{error}</p>
                <button type="button" className="shop-retry-btn" onClick={() => void loadData()}>
                  Try again
                </button>
              </div>
            ) : products.length === 0 ? (
              <div className="shop-status-box">
                <h3>No products found</h3>
                <p>Try clearing or adjusting your filters to find what you're looking for.</p>
                <button type="button" className="shop-retry-btn" onClick={clearFilters}>
                  Clear all filters
                </button>
              </div>
            ) : (
              <>
                <div className="products-grid">
                  {paginatedProducts.map((product) => {
                  const imageUrl = images[product.id] || `https://picsum.photos/seed/${product.slug}/600/600`
                  const categoryName = categoryMap.get(product.categoryId) || 'Product'
                  const cartQuantity = cartQuantityByProductId.get(product.id) ?? 0
                  const cartHasAllStock = cartQuantity >= product.stockQuantity && product.stockQuantity > 0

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
                        <div className="product-meta-row">
                          <span className="product-category-tag">{categoryName}</span>
                          {product.rating !== null && product.rating !== undefined && (
                            <span className="product-rating">⭐ {Number(product.rating).toFixed(1)}</span>
                          )}
                        </div>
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
                          <button
                            type="button"
                            className="add-to-cart-btn"
                            disabled={product.stockQuantity <= 0 || cartHasAllStock || addingProductId === product.id}
                            onClick={() => void handleAddToCart(product)}
                          >
                            {product.stockQuantity <= 0
                              ? 'Out of Stock'
                              : cartHasAllStock
                                ? 'Cart Full'
                              : addingProductId === product.id
                                ? 'Adding...'
                                : addedProductId === product.id
                                  ? 'Added ✓'
                                  : 'Add to Cart'}
                          </button>
                        </div>
                        {cartErrorByProductId[product.id] && (
                          <p className="cart-item-error">{cartErrorByProductId[product.id]}</p>
                        )}
                      </div>
                    </article>
                  )
                })}
                </div>

                {totalPages > 1 && (
                  <nav className="products-pagination" aria-label="Product pagination">
                    <button
                      type="button"
                      className="pagination-btn"
                      disabled={currentPage === 1}
                      onClick={() => setCurrentPage((page) => Math.max(1, page - 1))}
                    >
                      Previous
                    </button>
                    <div className="pagination-pages">
                      {pageNumbers.map((pageNumber) => (
                        <button
                          key={pageNumber}
                          type="button"
                          className={`pagination-btn ${currentPage === pageNumber ? 'active' : ''}`}
                          onClick={() => setCurrentPage(pageNumber)}
                          aria-current={currentPage === pageNumber ? 'page' : undefined}
                        >
                          {pageNumber}
                        </button>
                      ))}
                    </div>
                    <button
                      type="button"
                      className="pagination-btn"
                      disabled={currentPage === totalPages}
                      onClick={() => setCurrentPage((page) => Math.min(totalPages, page + 1))}
                    >
                      Next
                    </button>
                  </nav>
                )}
              </>
            )}
          </section>
        </div>
      </div>
    </main>
  )
}
