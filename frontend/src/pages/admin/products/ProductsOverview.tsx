import { useEffect, useState, type FormEvent } from 'react'
import { createAdminProduct, deleteAdminProduct, getAdminProducts, updateAdminProduct } from '../../../api/adminApi'
import { getCategories } from '../../../api/catalogApi'
import { useAuth } from '../../../context/useAuth'
import type { AdminProduct, AdminProductInput } from '../../../types/admin'
import type { Category } from '../../../types/catalog'
import { AdminLayout } from '../AdminLayout'

const emptyProduct: AdminProductInput = {
  categoryId: 0,
  brand: '',
  name: '',
  slug: '',
  sku: '',
  description: '',
  price: 0,
  rating: 0,
  stockQuantity: 0,
  active: true,
}

export const ProductsOverview = () => {
  const { token } = useAuth()
  const [categories, setCategories] = useState<Category[]>([])
  const [products, setProducts] = useState<AdminProduct[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [successMessage, setSuccessMessage] = useState<string | null>(null)
  const [productForm, setProductForm] = useState<AdminProductInput>(emptyProduct)
  const [editingProductId, setEditingProductId] = useState<number | null>(null)
  const [productSaving, setProductSaving] = useState(false)

  useEffect(() => {
    const loadData = async () => {
      try {
        setLoading(true)
        setError(null)
        const [categoryData, productData] = await Promise.all([getCategories(), getAdminProducts(token)])
        setCategories(categoryData)
        setProducts(productData)
        setProductForm((current) => ({ ...current, categoryId: current.categoryId || categoryData[0]?.id || 0 }))
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Could not load products.')
      } finally {
        setLoading(false)
      }
    }

    void loadData()
  }, [token])

  const resetProductForm = () => {
    setEditingProductId(null)
    setProductForm({ ...emptyProduct, categoryId: categories[0]?.id || 0 })
  }

  const handleProductSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setProductSaving(true)
    setSuccessMessage(null)
    setError(null)

    try {
      const saved = editingProductId
        ? await updateAdminProduct(token, editingProductId, productForm)
        : await createAdminProduct(token, productForm)
      setProducts((current) => {
        const next = editingProductId
          ? current.map((product) => (product.id === saved.id ? saved : product))
          : [saved, ...current]
        return [...next].sort((left, right) => right.id - left.id)
      })
      setSuccessMessage(editingProductId ? 'Product updated.' : 'Product created.')
      resetProductForm()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not save the product.')
    } finally {
      setProductSaving(false)
    }
  }

  const handleEditProduct = (product: AdminProduct) => {
    setEditingProductId(product.id)
    setProductForm({
      categoryId: product.categoryId,
      brand: product.brand ?? '',
      name: product.name,
      slug: product.slug,
      sku: product.sku,
      description: product.description,
      price: product.price,
      rating: product.rating ?? 0,
      stockQuantity: product.stockQuantity,
      active: product.active,
    })
  }

  const handleDeleteProduct = async (id: number) => {
    setError(null)
    setSuccessMessage(null)
    try {
      await deleteAdminProduct(token, id)
      setProducts((current) => current.filter((product) => product.id !== id))
      if (editingProductId === id) {
        resetProductForm()
      }
      setSuccessMessage('Product deleted.')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not delete the product.')
    }
  }

  return (
    <AdminLayout
      title="Products"
      description="Create, edit, and remove catalog products."
      error={error}
      successMessage={successMessage}
    >
      {loading ? (
        <section className="admin-card">
          <p>Loading products...</p>
        </section>
      ) : (
        <section className="admin-grid admin-grid-products">
          <article className="admin-card">
            <div className="admin-card-header">
              <div>
                <h2>{editingProductId ? 'Edit product' : 'New product'}</h2>
              </div>
            </div>

            <form className="admin-form" onSubmit={handleProductSubmit}>
              <div className="admin-form-row admin-form-row-2">
                <label>
                  Category
                  <select
                    value={productForm.categoryId}
                    onChange={(event) => setProductForm((current) => ({ ...current, categoryId: Number(event.target.value) }))}
                    required
                  >
                    {categories.map((category) => (
                      <option key={category.id} value={category.id}>
                        {category.name}
                      </option>
                    ))}
                  </select>
                </label>
                <label>
                  Brand
                  <input
                    value={productForm.brand}
                    onChange={(event) => setProductForm((current) => ({ ...current, brand: event.target.value }))}
                  />
                </label>
              </div>
              <div className="admin-form-row admin-form-row-2">
                <label>
                  Name
                  <input
                    value={productForm.name}
                    onChange={(event) => setProductForm((current) => ({ ...current, name: event.target.value }))}
                    required
                  />
                </label>
                <label>
                  Slug
                  <input
                    value={productForm.slug}
                    onChange={(event) => setProductForm((current) => ({ ...current, slug: event.target.value }))}
                    required
                  />
                </label>
              </div>
              <div className="admin-form-row admin-form-row-3">
                <label>
                  SKU
                  <input
                    value={productForm.sku}
                    onChange={(event) => setProductForm((current) => ({ ...current, sku: event.target.value }))}
                    required
                  />
                </label>
                <label>
                  Price
                  <input
                    type="number"
                    step="0.01"
                    min="0.01"
                    value={productForm.price}
                    onChange={(event) => setProductForm((current) => ({ ...current, price: Number(event.target.value) }))}
                    required
                  />
                </label>
                <label>
                  Rating
                  <input
                    type="number"
                    step="0.1"
                    min="0"
                    max="5"
                    value={productForm.rating}
                    onChange={(event) => setProductForm((current) => ({ ...current, rating: Number(event.target.value) }))}
                  />
                </label>
              </div>
              <div className="admin-form-row admin-form-row-2">
                <label>
                  Stock quantity
                  <input
                    type="number"
                    min="0"
                    value={productForm.stockQuantity}
                    onChange={(event) => setProductForm((current) => ({ ...current, stockQuantity: Number(event.target.value) }))}
                    required
                  />
                </label>
                <label className="admin-checkbox admin-checkbox-inline">
                  <input
                    type="checkbox"
                    checked={productForm.active}
                    onChange={(event) => setProductForm((current) => ({ ...current, active: event.target.checked }))}
                  />
                  Active
                </label>
              </div>
              <label>
                Description
                <textarea
                  rows={4}
                  value={productForm.description}
                  onChange={(event) => setProductForm((current) => ({ ...current, description: event.target.value }))}
                />
              </label>
              <div className="admin-actions-row">
                <button type="submit" className="admin-primary-btn" disabled={productSaving}>
                  {productSaving ? 'Saving...' : editingProductId ? 'Update product' : 'Create product'}
                </button>
                {editingProductId && (
                  <button type="button" className="admin-secondary-btn" onClick={resetProductForm}>
                    Cancel edit
                  </button>
                )}
              </div>
            </form>
          </article>

          <article className="admin-card">
            <div className="admin-card-header">
              <div>
                <h2>Catalog</h2>
                <p>{products.length} products</p>
              </div>
            </div>

            <div className="admin-list admin-list-scrollable">
              {products.length === 0 ? (
                <div className="admin-empty-state">No products yet.</div>
              ) : (
                products.map((product) => (
                  <div key={product.id} className="admin-list-item">
                    <div>
                      <strong>{product.name}</strong>
                      <p>
                        SKU {product.sku} • ${Number(product.price).toFixed(2)} • stock {product.stockQuantity}
                      </p>
                    </div>
                    <div className="admin-inline-actions">
                      <span className={`admin-status-chip ${product.active ? 'active' : 'inactive'}`}>{product.active ? 'Active' : 'Inactive'}</span>
                      <button type="button" className="admin-secondary-btn" onClick={() => handleEditProduct(product)}>
                        Edit
                      </button>
                      <button type="button" className="admin-danger-btn" onClick={() => void handleDeleteProduct(product.id)}>
                        Delete
                      </button>
                    </div>
                  </div>
                ))
              )}
            </div>
          </article>
        </section>
      )}
    </AdminLayout>
  )
}
