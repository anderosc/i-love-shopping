import { useEffect, useState, type FormEvent } from 'react'
import { deleteAdminProductImage, getAdminProductImages, getAdminProducts, uploadAdminProductImage } from '../../../api/adminApi'
import { mediaUrl } from '../../../config/apiconfig'
import { useAuth } from '../../../context/useAuth'
import type { AdminProduct } from '../../../types/admin'
import type { ProductImage } from '../../../types/catalog'
import { AdminLayout } from '../AdminLayout'

export const ProductImages = () => {
  const { token } = useAuth()
  const [products, setProducts] = useState<AdminProduct[]>([])
  const [productSearch, setProductSearch] = useState('')
  const [selectedProductId, setSelectedProductId] = useState<number | null>(null)
  const [images, setImages] = useState<ProductImage[]>([])
  const [loadingProducts, setLoadingProducts] = useState(true)
  const [loadingImages, setLoadingImages] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [successMessage, setSuccessMessage] = useState<string | null>(null)
  const [file, setFile] = useState<File | null>(null)
  const [altText, setAltText] = useState('')
  const [sortOrder, setSortOrder] = useState(0)
  const [primaryImage, setPrimaryImage] = useState(false)
  const [uploading, setUploading] = useState(false)
  const [fileInputKey, setFileInputKey] = useState(0)

  useEffect(() => {
    const loadProducts = async () => {
      try {
        setLoadingProducts(true)
        setError(null)
        setProducts(await getAdminProducts(token))
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Could not load products.')
      } finally {
        setLoadingProducts(false)
      }
    }

    void loadProducts()
  }, [token])

  useEffect(() => {
    if (selectedProductId === null) {
      setImages([])
      return
    }

    const loadImages = async () => {
      try {
        setLoadingImages(true)
        setError(null)
        const data = await getAdminProductImages(token, selectedProductId)
        setImages([...data].sort((left, right) => Number(right.primaryImage) - Number(left.primaryImage) || left.sortOrder - right.sortOrder))
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Could not load product images.')
      } finally {
        setLoadingImages(false)
      }
    }

    void loadImages()
  }, [selectedProductId, token])

  const selectedProduct = products.find((product) => product.id === selectedProductId) ?? null
  const normalizedSearch = productSearch.trim().toLowerCase()
  const filteredProducts = normalizedSearch
    ? products.filter((product) =>
        product.name.toLowerCase().includes(normalizedSearch) || product.sku.toLowerCase().includes(normalizedSearch))
    : products

  const handleUpload = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (selectedProductId === null || !file) {
      setError('Select a product and choose an image file first.')
      return
    }

    setUploading(true)
    setError(null)
    setSuccessMessage(null)

    try {
      const saved = await uploadAdminProductImage(token, {
        productId: selectedProductId,
        image: file,
        altText: altText.trim() || undefined,
        sortOrder,
        primaryImage,
      })
      setImages((current) => {
        const next = primaryImage ? current.map((image) => ({ ...image, primaryImage: false })) : current
        return [...next, saved].sort((left, right) => Number(right.primaryImage) - Number(left.primaryImage) || left.sortOrder - right.sortOrder)
      })
      setSuccessMessage('Image uploaded.')
      setFile(null)
      setAltText('')
      setSortOrder(images.length + 1)
      setPrimaryImage(false)
      setFileInputKey((key) => key + 1)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not upload the image.')
    } finally {
      setUploading(false)
    }
  }

  const handleDelete = async (id: number) => {
    setError(null)
    setSuccessMessage(null)
    try {
      await deleteAdminProductImage(token, id)
      setImages((current) => current.filter((image) => image.id !== id))
      setSuccessMessage('Image deleted.')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not delete the image.')
    }
  }

  return (
    <AdminLayout
      title="Product Images"
      description="Upload, review, and remove images for catalog products."
      error={error}
      successMessage={successMessage}
    >
      <section className="admin-grid admin-grid-products">
        <article className="admin-card">
          <div className="admin-card-header">
            <div>
              <h2>Select a product</h2>
              <p>{loadingProducts ? 'Loading products...' : `${products.length} products`}</p>
            </div>
          </div>

          <div className="admin-form">
            <label>
              Search products
              <input
                type="search"
                placeholder="Search by name or SKU"
                value={productSearch}
                onChange={(event) => setProductSearch(event.target.value)}
              />
            </label>
          </div>

          <div className="admin-list admin-list-scrollable">
            {!loadingProducts && filteredProducts.length === 0 ? (
              <div className="admin-empty-state">No products match your search.</div>
            ) : (
              filteredProducts.map((product) => (
                <button
                  key={product.id}
                  type="button"
                  className={`admin-list-item admin-select-item${product.id === selectedProductId ? ' selected' : ''}`}
                  onClick={() => setSelectedProductId(product.id)}
                >
                  <strong>{product.name}</strong>
                  <p>SKU {product.sku}</p>
                </button>
              ))
            )}
          </div>
        </article>

        <article className="admin-card">
          <div className="admin-card-header">
            <div>
              <h2>{selectedProduct ? `Images for ${selectedProduct.name}` : 'Images'}</h2>
              <p>{selectedProduct ? `${images.length} image(s)` : 'Pick a product from the list to manage its images.'}</p>
            </div>
          </div>

          {selectedProduct && (
            <form className="admin-form" onSubmit={handleUpload}>
              <label>
                Image file
                <input
                  key={fileInputKey}
                  type="file"
                  accept="image/*"
                  onChange={(event) => setFile(event.target.files?.[0] ?? null)}
                  required
                />
              </label>
              <label>
                Alt text
                <input value={altText} onChange={(event) => setAltText(event.target.value)} placeholder="Describe the image" />
              </label>
              <div className="admin-form-row">
                <label>
                  Sort order
                  <input type="number" min="0" value={sortOrder} onChange={(event) => setSortOrder(Number(event.target.value))} />
                </label>
                <label className="admin-checkbox">
                  <input type="checkbox" checked={primaryImage} onChange={(event) => setPrimaryImage(event.target.checked)} />
                  Primary image
                </label>
              </div>
              <div className="admin-actions-row">
                <button type="submit" className="admin-primary-btn" disabled={uploading || !file}>
                  {uploading ? 'Uploading...' : 'Upload image'}
                </button>
              </div>
            </form>
          )}

          <div className="admin-image-grid">
            {loadingImages ? (
              <p>Loading images...</p>
            ) : selectedProduct && images.length === 0 ? (
              <div className="admin-empty-state">This product has no images yet.</div>
            ) : (
              images.map((image) => (
                <figure key={image.id} className="admin-image-card">
                  <img src={mediaUrl(image.thumbnailUrl || image.imageUrl)} alt={image.altText ?? selectedProduct?.name ?? 'Product image'} />
                  <figcaption>
                    <div>
                      {image.primaryImage && <span className="admin-status-chip active">Primary</span>}
                      <p>Order {image.sortOrder}</p>
                      {image.altText && <p>{image.altText}</p>}
                    </div>
                    <button type="button" className="admin-danger-btn" onClick={() => handleDelete(image.id)}>
                      Delete
                    </button>
                  </figcaption>
                </figure>
              ))
            )}
          </div>
        </article>
      </section>
    </AdminLayout>
  )
}
