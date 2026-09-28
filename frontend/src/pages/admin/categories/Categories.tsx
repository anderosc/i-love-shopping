import { useEffect, useState, type FormEvent } from 'react'
import { createAdminCategory, deleteAdminCategory, getAdminCategories, updateAdminCategory, type CategoryInput } from '../../../api/adminApi'
import { useAuth } from '../../../context/useAuth'
import type { Category } from '../../../types/catalog'
import { AdminLayout } from '../AdminLayout'

const emptyCategory: CategoryInput = {
  parentId: null,
  name: '',
  slug: '',
  description: '',
  active: true,
}

const slugify = (value: string) =>
  value
    .toLowerCase()
    .trim()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '')

export const Categories = () => {
  const { token } = useAuth()
  const [categories, setCategories] = useState<Category[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [successMessage, setSuccessMessage] = useState<string | null>(null)
  const [form, setForm] = useState<CategoryInput>(emptyCategory)
  const [editingId, setEditingId] = useState<number | null>(null)
  const [saving, setSaving] = useState(false)
  const [slugTouched, setSlugTouched] = useState(false)

  useEffect(() => {
    const loadData = async () => {
      try {
        setLoading(true)
        setError(null)
        setCategories(await getAdminCategories(token))
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Could not load categories.')
      } finally {
        setLoading(false)
      }
    }

    void loadData()
  }, [token])

  const resetForm = () => {
    setEditingId(null)
    setForm(emptyCategory)
    setSlugTouched(false)
  }

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setSaving(true)
    setError(null)
    setSuccessMessage(null)

    try {
      const payload: CategoryInput = { ...form, slug: form.slug.trim() || slugify(form.name) }
      const saved = editingId !== null
        ? await updateAdminCategory(token, editingId, payload)
        : await createAdminCategory(token, payload)

      setCategories((current) => {
        const next = editingId !== null
          ? current.map((category) => (category.id === saved.id ? saved : category))
          : [...current, saved]
        return [...next].sort((left, right) => left.name.localeCompare(right.name))
      })
      setSuccessMessage(editingId !== null ? 'Category updated.' : 'Category created.')
      resetForm()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not save the category.')
    } finally {
      setSaving(false)
    }
  }

  const handleEdit = (category: Category) => {
    setEditingId(category.id)
    setSlugTouched(true)
    setForm({
      parentId: category.parentId,
      name: category.name,
      slug: category.slug,
      description: category.description ?? '',
      active: category.active,
    })
  }

  const handleDelete = async (id: number) => {
    setError(null)
    setSuccessMessage(null)
    try {
      await deleteAdminCategory(token, id)
      setCategories((current) => current.filter((category) => category.id !== id))
      if (editingId === id) {
        resetForm()
      }
      setSuccessMessage('Category deleted.')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not delete the category.')
    }
  }

  const parentName = (parentId: number | null) =>
    parentId === null ? null : categories.find((category) => category.id === parentId)?.name ?? `#${parentId}`

  return (
    <AdminLayout
      title="Categories"
      description="Create, edit, and remove catalog categories."
      error={error}
      successMessage={successMessage}
    >
      <section className="admin-grid">
        <article className="admin-card">
          <div className="admin-card-header">
            <div>
              <h2>{editingId !== null ? 'Edit category' : 'New category'}</h2>
            </div>
          </div>

          <form className="admin-form" onSubmit={handleSubmit}>
            <label>
              Name
              <input
                value={form.name}
                onChange={(event) => {
                  const name = event.target.value
                  setForm((current) => ({ ...current, name, slug: slugTouched ? current.slug : slugify(name) }))
                }}
                required
              />
            </label>
            <label>
              Slug
              <input
                value={form.slug}
                onChange={(event) => {
                  setSlugTouched(true)
                  setForm((current) => ({ ...current, slug: event.target.value }))
                }}
                placeholder="auto-generated from name"
              />
            </label>
            <label>
              Parent category
              <select
                value={form.parentId ?? ''}
                onChange={(event) => setForm((current) => ({ ...current, parentId: event.target.value ? Number(event.target.value) : null }))}
              >
                <option value="">None (top level)</option>
                {categories
                  .filter((category) => category.id !== editingId)
                  .map((category) => (
                    <option key={category.id} value={category.id}>
                      {category.name}
                    </option>
                  ))}
              </select>
            </label>
            <label>
              Description
              <textarea
                value={form.description}
                onChange={(event) => setForm((current) => ({ ...current, description: event.target.value }))}
                rows={3}
              />
            </label>
            <label className="admin-checkbox">
              <input
                type="checkbox"
                checked={form.active}
                onChange={(event) => setForm((current) => ({ ...current, active: event.target.checked }))}
              />
              Active
            </label>
            <div className="admin-actions-row">
              <button type="submit" className="admin-primary-btn" disabled={saving}>
                {saving ? 'Saving...' : editingId !== null ? 'Update category' : 'Create category'}
              </button>
              {editingId !== null && (
                <button type="button" className="admin-secondary-btn" onClick={resetForm}>
                  Cancel edit
                </button>
              )}
            </div>
          </form>
        </article>

        <article className="admin-card">
          <div className="admin-card-header">
            <div>
              <h2>Existing categories</h2>
              <p>{loading ? 'Loading...' : `${categories.length} categories`}</p>
            </div>
          </div>

          <div className="admin-list admin-list-scrollable">
            {loading ? (
              <p>Loading categories...</p>
            ) : categories.length === 0 ? (
              <div className="admin-empty-state">No categories yet.</div>
            ) : (
              categories.map((category) => (
                <div key={category.id} className="admin-list-item">
                  <div className="admin-order-head">
                    <div>
                      <strong>{category.name}</strong>
                      <p>ID: {category.id}</p>
                      <p>/{category.slug}</p>
                      {parentName(category.parentId) && <p>Parent: {parentName(category.parentId)}</p>}
                      {category.description && <p>{category.description}</p>}
                    </div>
                    <span className={`admin-status-chip ${category.active ? 'active' : 'inactive'}`}>
                      {category.active ? 'Active' : 'Inactive'}
                    </span>
                  </div>
                  <div className="admin-inline-actions">
                    <button type="button" className="admin-secondary-btn" onClick={() => handleEdit(category)}>
                      Edit
                    </button>
                    <button type="button" className="admin-danger-btn" onClick={() => handleDelete(category.id)}>
                      Delete
                    </button>
                  </div>
                </div>
              ))
            )}
          </div>
        </article>
      </section>
    </AdminLayout>
  )
}
