import { useEffect, useState, type FormEvent } from 'react'
import { createDeliveryOption, deleteDeliveryOption, getAdminDeliveryOptions, updateDeliveryOption } from '../../../api/adminApi'
import { useAuth } from '../../../context/useAuth'
import type { DeliveryOption, DeliveryOptionInput } from '../../../types/admin'
import { AdminLayout } from '../AdminLayout'

const emptyDeliveryOption: DeliveryOptionInput = {
  name: '',
  description: '',
  price: 0,
  estimatedDaysMin: 1,
  estimatedDaysMax: 3,
  active: true,
}

export const DeliveryOptions = () => {
  const { token } = useAuth()
  const [deliveryOptions, setDeliveryOptions] = useState<DeliveryOption[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [successMessage, setSuccessMessage] = useState<string | null>(null)
  const [deliveryForm, setDeliveryForm] = useState<DeliveryOptionInput>(emptyDeliveryOption)
  const [editingDeliveryId, setEditingDeliveryId] = useState<string | null>(null)
  const [deliverySaving, setDeliverySaving] = useState(false)

  useEffect(() => {
    const loadData = async () => {
      try {
        setLoading(true)
        setError(null)
        setDeliveryOptions(await getAdminDeliveryOptions(token))
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Could not load delivery options.')
      } finally {
        setLoading(false)
      }
    }

    void loadData()
  }, [token])

  const resetDeliveryForm = () => {
    setEditingDeliveryId(null)
    setDeliveryForm(emptyDeliveryOption)
  }

  const handleDeliverySubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setDeliverySaving(true)
    setSuccessMessage(null)
    setError(null)

    try {
      const saved = editingDeliveryId
        ? await updateDeliveryOption(token, editingDeliveryId, deliveryForm)
        : await createDeliveryOption(token, deliveryForm)

      setDeliveryOptions((current) => {
        const next = editingDeliveryId
          ? current.map((option) => (option.id === saved.id ? saved : option))
          : [saved, ...current]
        return [...next].sort((left, right) => Number(right.active) - Number(left.active) || left.name.localeCompare(right.name))
      })
      setSuccessMessage(editingDeliveryId ? 'Delivery option updated.' : 'Delivery option created.')
      resetDeliveryForm()
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not save the delivery option.')
    } finally {
      setDeliverySaving(false)
    }
  }

  const handleEditDelivery = (option: DeliveryOption) => {
    setEditingDeliveryId(option.id)
    setDeliveryForm({
      name: option.name,
      description: option.description ?? '',
      price: option.price,
      estimatedDaysMin: option.estimatedDaysMin,
      estimatedDaysMax: option.estimatedDaysMax,
      active: option.active,
    })
  }

  const handleDeleteDelivery = async (id: string) => {
    setError(null)
    setSuccessMessage(null)
    try {
      await deleteDeliveryOption(token, id)
      setDeliveryOptions((current) => current.filter((option) => option.id !== id))
      if (editingDeliveryId === id) {
        resetDeliveryForm()
      }
      setSuccessMessage('Delivery option deleted.')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not delete the delivery option.')
    }
  }

  return (
    <AdminLayout
      title="Delivery Options"
      description="Create, edit, or disable delivery methods."
      error={error}
      successMessage={successMessage}
    >
      <section className="admin-grid">
        <article className="admin-card">
          <div className="admin-card-header">
            <div>
              <h2>{editingDeliveryId ? 'Edit option' : 'New option'}</h2>
            </div>
          </div>

          <form className="admin-form" onSubmit={handleDeliverySubmit}>
            <label>
              Name
              <input
                value={deliveryForm.name}
                onChange={(event) => setDeliveryForm((current) => ({ ...current, name: event.target.value }))}
                required
              />
            </label>
            <label>
              Description
              <textarea
                value={deliveryForm.description}
                onChange={(event) => setDeliveryForm((current) => ({ ...current, description: event.target.value }))}
                rows={3}
              />
            </label>
            <div className="admin-form-row">
              <label>
                Price
                <input
                  type="number"
                  min="0"
                  step="0.01"
                  value={deliveryForm.price}
                  onChange={(event) => setDeliveryForm((current) => ({ ...current, price: Number(event.target.value) }))}
                  required
                />
              </label>
              <label>
                Min days
                <input
                  type="number"
                  min="0"
                  value={deliveryForm.estimatedDaysMin}
                  onChange={(event) => setDeliveryForm((current) => ({ ...current, estimatedDaysMin: Number(event.target.value) }))}
                  required
                />
              </label>
              <label>
                Max days
                <input
                  type="number"
                  min={deliveryForm.estimatedDaysMin}
                  value={deliveryForm.estimatedDaysMax}
                  onChange={(event) => setDeliveryForm((current) => ({ ...current, estimatedDaysMax: Number(event.target.value) }))}
                  required
                />
              </label>
            </div>
            <label className="admin-checkbox">
              <input
                type="checkbox"
                checked={deliveryForm.active}
                onChange={(event) => setDeliveryForm((current) => ({ ...current, active: event.target.checked }))}
              />
              Active
            </label>
            <div className="admin-actions-row">
              <button type="submit" className="admin-primary-btn" disabled={deliverySaving}>
                {deliverySaving ? 'Saving...' : editingDeliveryId ? 'Update option' : 'Create option'}
              </button>
              {editingDeliveryId && (
                <button type="button" className="admin-secondary-btn" onClick={resetDeliveryForm}>
                  Cancel edit
                </button>
              )}
            </div>
          </form>
        </article>

        <article className="admin-card">
          <div className="admin-card-header">
            <div>
              <h2>Available options</h2>
            </div>
          </div>

          <div className="admin-list">
            {loading ? (
              <p>Loading delivery options...</p>
            ) : deliveryOptions.length === 0 ? (
              <div className="admin-empty-state">No delivery options yet.</div>
            ) : (
              deliveryOptions.map((option) => (
                <div key={option.id} className="admin-list-item">
                  <div>
                    <strong>{option.name}</strong>
                    <p>
                      {option.description || 'No description'} • ${Number(option.price).toFixed(2)} • {option.estimatedDaysMin}-{option.estimatedDaysMax} days
                    </p>
                  </div>
                  <div className="admin-inline-actions">
                    <span className={`admin-status-chip ${option.active ? 'active' : 'inactive'}`}>{option.active ? 'Active' : 'Inactive'}</span>
                    <button type="button" className="admin-secondary-btn" onClick={() => handleEditDelivery(option)}>
                      Edit
                    </button>
                    <button type="button" className="admin-danger-btn" onClick={() => void handleDeleteDelivery(option.id)}>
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
