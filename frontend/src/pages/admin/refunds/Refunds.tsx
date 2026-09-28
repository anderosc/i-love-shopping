import { useEffect, useState, type FormEvent } from 'react'
import { createAdminRefund, getAdminOrders, getAdminRefunds } from '../../../api/adminApi'
import { useAuth } from '../../../context/useAuth'
import type { AdminOrder, AdminRefund } from '../../../types/admin'
import { AdminLayout } from '../AdminLayout'

const formatMoney = (amount: number, currency: string) =>
  new Intl.NumberFormat(undefined, { style: 'currency', currency }).format(amount)

const formatDate = (value: string | null) => (value ? new Date(value).toLocaleString() : '—')

export const Refunds = () => {
  const { token } = useAuth()
  const [refunds, setRefunds] = useState<AdminRefund[]>([])
  const [orders, setOrders] = useState<AdminOrder[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [successMessage, setSuccessMessage] = useState<string | null>(null)
  const [orderSearch, setOrderSearch] = useState('')
  const [selectedOrderId, setSelectedOrderId] = useState<number | null>(null)
  const [amount, setAmount] = useState('')
  const [reason, setReason] = useState('')
  const [saving, setSaving] = useState(false)

  const loadData = async () => {
    try {
      setLoading(true)
      setError(null)
      const [refundData, orderData] = await Promise.all([getAdminRefunds(token), getAdminOrders(token)])
      setRefunds(refundData)
      setOrders(orderData)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not load refunds.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void loadData()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [token])

  const refundedOrderIds = new Set(refunds.map((refund) => refund.orderId))
  const normalizedSearch = orderSearch.trim().toLowerCase()
  const refundableOrders = orders
    .filter((order) => order.status === 'PAYMENT_SUCCESSFUL' && !refundedOrderIds.has(order.id))
    .filter((order) =>
      !normalizedSearch ||
      order.orderNumber.toLowerCase().includes(normalizedSearch) ||
      order.userEmail?.toLowerCase().includes(normalizedSearch))

  const selectedOrder = orders.find((order) => order.id === selectedOrderId) ?? null

  const handleSelectOrder = (order: AdminOrder) => {
    setSelectedOrderId(order.id)
    setAmount(String(order.total))
    setReason('')
  }

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (selectedOrderId === null) {
      setError('Select an order to refund.')
      return
    }

    setSaving(true)
    setError(null)
    setSuccessMessage(null)

    try {
      const saved = await createAdminRefund(token, selectedOrderId, {
        amount: amount.trim() ? Number(amount) : null,
        reason: reason.trim(),
      })
      setRefunds((current) => [saved, ...current])
      setOrders((current) => current.map((order) => (order.id === selectedOrderId ? { ...order, status: 'REFUND_PENDING' } : order)))
      setSuccessMessage(`Refund requested for order ${saved.orderNumber}. It will be processed shortly.`)
      setSelectedOrderId(null)
      setAmount('')
      setReason('')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not request the refund.')
    } finally {
      setSaving(false)
    }
  }

  const statusClass = (status: string) => (status === 'SUCCESSFUL' ? 'active' : 'inactive')

  return (
    <AdminLayout
      title="Refunds"
      description="Issue refunds for paid orders and track their processing status."
      error={error}
      successMessage={successMessage}
    >
      <section className="admin-grid">
        <article className="admin-card">
          <div className="admin-card-header">
            <div>
              <h2>Request a refund</h2>
              <p>Only orders with a successful payment and no existing refund are listed.</p>
            </div>
          </div>

          <div className="admin-form">
            <label>
              Find order
              <input
                type="search"
                placeholder="Order number or customer email"
                value={orderSearch}
                onChange={(event) => setOrderSearch(event.target.value)}
              />
            </label>
          </div>

          <div className="admin-list admin-list-scrollable">
            {loading ? (
              <p>Loading orders...</p>
            ) : refundableOrders.length === 0 ? (
              <div className="admin-empty-state">No refundable orders found.</div>
            ) : (
              refundableOrders.map((order) => (
                <button
                  key={order.id}
                  type="button"
                  className={`admin-list-item admin-select-item${order.id === selectedOrderId ? ' selected' : ''}`}
                  onClick={() => handleSelectOrder(order)}
                >
                  <strong>{order.orderNumber}</strong>
                  <p>{order.userEmail}</p>
                  <p>{formatMoney(order.total, order.currency)} · {formatDate(order.placedAt ?? order.createdAt)}</p>
                </button>
              ))
            )}
          </div>

          {selectedOrder && (
            <form className="admin-form" onSubmit={handleSubmit}>
              <h3>Refund {selectedOrder.orderNumber}</h3>
              <label>
                Amount ({selectedOrder.currency})
                <input
                  type="number"
                  min="0.01"
                  max={selectedOrder.total}
                  step="0.01"
                  value={amount}
                  onChange={(event) => setAmount(event.target.value)}
                  required
                />
              </label>
              <label>
                Reason
                <textarea value={reason} onChange={(event) => setReason(event.target.value)} rows={3} placeholder="Optional note for the customer and audit log" />
              </label>
              <div className="admin-actions-row">
                <button type="submit" className="admin-primary-btn" disabled={saving}>
                  {saving ? 'Submitting...' : 'Issue refund'}
                </button>
                <button type="button" className="admin-secondary-btn" onClick={() => setSelectedOrderId(null)}>
                  Cancel
                </button>
              </div>
            </form>
          )}
        </article>

        <article className="admin-card">
          <div className="admin-card-header">
            <div>
              <h2>Refund history</h2>
              <p>{loading ? 'Loading...' : `${refunds.length} refund(s)`}</p>
            </div>
            <button type="button" className="admin-secondary-btn" onClick={() => void loadData()} disabled={loading}>
              Refresh
            </button>
          </div>

          <div className="admin-list admin-list-scrollable">
            {loading ? (
              <p>Loading refunds...</p>
            ) : refunds.length === 0 ? (
              <div className="admin-empty-state">No refunds yet.</div>
            ) : (
              refunds.map((refund) => (
                <div key={refund.id} className="admin-list-item">
                  <div className="admin-order-head">
                    <div>
                      <strong>{refund.orderNumber}</strong>
                      <p>{refund.userEmail ?? 'Guest'}</p>
                      {refund.reason && <p>{refund.reason}</p>}
                    </div>
                    <div className="admin-order-meta">
                      <span className={`admin-status-chip ${statusClass(refund.status)}`}>{refund.status}</span>
                      <strong>{formatMoney(refund.amount, refund.currency)}</strong>
                    </div>
                  </div>
                  <p>Requested {formatDate(refund.createdAt)}{refund.createdBy ? ` by ${refund.createdBy}` : ''}</p>
                  <p>Processed {formatDate(refund.processedAt)}</p>
                  {refund.providerRefundId && <p>Provider ref: {refund.providerRefundId}</p>}
                  <p>Order status: {refund.orderStatus}</p>
                </div>
              ))
            )}
          </div>
        </article>
      </section>
    </AdminLayout>
  )
}
