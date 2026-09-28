import { useEffect, useMemo, useState } from 'react'
import { getAdminOrders, updateAdminOrderStatus } from '../../../api/adminApi'
import { useAuth } from '../../../context/useAuth'
import type { AdminOrder } from '../../../types/admin'
import type { OrderStatus as OrderStatusValue } from '../../../types/order'
import { AdminLayout } from '../AdminLayout'

const ORDER_STATUSES: OrderStatusValue[] = ['PENDING_PAYMENT', 'PAYMENT_SUCCESSFUL', 'SHIPPED', 'DELIVERED', 'PAYMENT_FAILED', 'CANCELED', 'REFUND_PENDING', 'REFUNDED']
const PAGE_SIZE = 10

function formatStatus(status: string) {
  return status
    .toLowerCase()
    .split('_')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ')
}

export const OrderStatus = () => {
  const { token } = useAuth()
  const [orders, setOrders] = useState<AdminOrder[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [successMessage, setSuccessMessage] = useState<string | null>(null)
  const [orderNoteById, setOrderNoteById] = useState<Record<number, string>>({})
  const [orderStatusById, setOrderStatusById] = useState<Record<number, string>>({})
  const [savingOrderId, setSavingOrderId] = useState<number | null>(null)
  const [searchTerm, setSearchTerm] = useState('')
  const [currentPage, setCurrentPage] = useState(1)

  useEffect(() => {
    const loadData = async () => {
      try {
        setLoading(true)
        setError(null)
        const orderData = await getAdminOrders(token)
        setOrders(orderData)
        setOrderStatusById(Object.fromEntries(orderData.map((order) => [order.id, order.status])))
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Could not load orders.')
      } finally {
        setLoading(false)
      }
    }

    void loadData()
  }, [token])

  const filteredOrders = useMemo(() => {
    const normalizedSearch = searchTerm.trim().toLowerCase()

    if (!normalizedSearch) {
      return orders
    }

    return orders.filter((order) => {
      const historyText = order.statusHistory
        .map((entry) => `${entry.status} ${entry.note ?? ''}`.toLowerCase())
        .join(' ')

      return [order.orderNumber, order.userEmail, formatStatus(order.status), historyText]
        .some((value) => value.toLowerCase().includes(normalizedSearch))
    })
  }, [orders, searchTerm])

  const totalPages = Math.max(1, Math.ceil(filteredOrders.length / PAGE_SIZE))

  useEffect(() => {
    setCurrentPage(1)
  }, [searchTerm])

  useEffect(() => {
    setCurrentPage((page) => Math.min(page, totalPages))
  }, [totalPages])

  const visibleOrders = useMemo(() => {
    const startIndex = (currentPage - 1) * PAGE_SIZE
    return filteredOrders.slice(startIndex, startIndex + PAGE_SIZE)
  }, [currentPage, filteredOrders])

  const handleOrderUpdate = async (orderId: number) => {
    setSavingOrderId(orderId)
    setError(null)
    setSuccessMessage(null)
    try {
      const updated = await updateAdminOrderStatus(token, orderId, orderStatusById[orderId], orderNoteById[orderId] ?? '')
      setOrders((current) => current.map((order) => (order.id === orderId ? updated : order)))
      setOrderNoteById((current) => ({ ...current, [orderId]: '' }))
      setSuccessMessage('Order status updated.')
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not update the order status.')
    } finally {
      setSavingOrderId(null)
    }
  }

  return (
    <AdminLayout
      title="Order Status Updates"
      description="Review all orders and record manual status changes."
      error={error}
      successMessage={successMessage}
    >
      <section className="admin-card">
        <div className="admin-order-toolbar">
          <label className="admin-users-search" htmlFor="admin-order-search">
            Search orders
            <input
              id="admin-order-search"
              type="search"
              value={searchTerm}
              onChange={(event) => setSearchTerm(event.target.value)}
              placeholder="Order number, customer, status, or note"
            />
          </label>
          {!loading && (
            <span className="admin-order-results-summary">
              Showing {visibleOrders.length} of {filteredOrders.length} matching order{filteredOrders.length === 1 ? '' : 's'}
            </span>
          )}
        </div>
        <div className="admin-list admin-list-tight">
          {loading ? (
            <p>Loading orders...</p>
          ) : filteredOrders.length === 0 ? (
            <div className="admin-empty-state">No orders match that search.</div>
          ) : (
            visibleOrders.map((order) => (
              <div key={order.id} className="admin-order-card">
                <div className="admin-order-head">
                  <div>
                    <strong>{order.orderNumber}</strong>
                    <p>{order.userEmail}</p>
                  </div>
                  <div className="admin-order-meta">
                    <span>{order.currency} {Number(order.total).toFixed(2)}</span>
                    <span>{new Date(order.createdAt).toLocaleDateString()}</span>
                  </div>
                </div>
                <div className="admin-form-row">
                  <label>
                    Status
                    <select
                      value={orderStatusById[order.id] ?? order.status}
                      onChange={(event) => setOrderStatusById((current) => ({ ...current, [order.id]: event.target.value }))}
                    >
                      {ORDER_STATUSES.map((status) => (
                        <option key={status} value={status}>
                          {formatStatus(status)}
                        </option>
                      ))}
                    </select>
                  </label>
                  <label className="admin-grow">
                    Note
                    <input
                      value={orderNoteById[order.id] ?? ''}
                      onChange={(event) => setOrderNoteById((current) => ({ ...current, [order.id]: event.target.value }))}
                      placeholder="Optional history note"
                    />
                  </label>
                </div>
                <button
                  type="button"
                  className="admin-primary-btn"
                  disabled={savingOrderId === order.id}
                  onClick={() => void handleOrderUpdate(order.id)}
                >
                  {savingOrderId === order.id ? 'Saving...' : 'Update order'}
                </button>
                <details className="admin-order-history" open={order.statusHistory.length === 0}>
                  <summary>
                    <span>History</span>
                    <span>{order.statusHistory.length} update{order.statusHistory.length === 1 ? '' : 's'}</span>
                  </summary>
                  {order.statusHistory.length === 0 ? (
                    <p>No status notes recorded yet.</p>
                  ) : (
                    <ul className="admin-order-history-list">
                      {order.statusHistory.map((entry, index) => (
                        <li key={`${entry.status}-${entry.createdAt}-${index}`}>
                          <span className="admin-order-history-status">{formatStatus(entry.status)}</span>
                          <span>{entry.note || 'Status updated.'}</span>
                          <time dateTime={entry.createdAt}>{new Date(entry.createdAt).toLocaleString()}</time>
                        </li>
                      ))}
                    </ul>
                  )}
                </details>
              </div>
            ))
          )}
        </div>
        {!loading && filteredOrders.length > 0 && (
          <div className="admin-inline-actions admin-users-pagination">
            <button
              type="button"
              className="admin-secondary-btn"
              disabled={currentPage === 1}
              onClick={() => setCurrentPage((page) => Math.max(1, page - 1))}
            >
              Previous
            </button>
            <span>Page {currentPage} of {totalPages}</span>
            <button
              type="button"
              className="admin-secondary-btn"
              disabled={currentPage === totalPages}
              onClick={() => setCurrentPage((page) => Math.min(totalPages, page + 1))}
            >
              Next
            </button>
          </div>
        )}
      </section>
    </AdminLayout>
  )
}
