import { useCallback, useEffect, useMemo, useState } from 'react'
import type { FormEvent } from 'react'
import { Link } from 'react-router-dom'
import Button from '../../components/button/Button'
import { cancelOrder, getOrder, listOrders } from '../../api/orderApi'
import { useAuth } from '../../context/useAuth'
import type { OrderDetails, OrderFilters, OrderSortBy, OrderStatus, OrderSummary, SortDirection } from '../../types/order'
import './OrdersPage.css'

const orderStatuses: Array<{ value: OrderStatus; label: string }> = [
  { value: 'PENDING_PAYMENT', label: 'Pending payment' },
  { value: 'PAYMENT_SUCCESSFUL', label: 'Payment successful' },
  { value: 'SHIPPED', label: 'Shipped' },
  { value: 'DELIVERED', label: 'Delivered' },
  { value: 'PAYMENT_FAILED', label: 'Payment failed' },
  { value: 'CANCELED', label: 'Canceled' },
  { value: 'REFUND_PENDING', label: 'Refund pending' },
  { value: 'REFUNDED', label: 'Refunded' },
]

const reviewableOrderStatuses = new Set<OrderStatus>(['PAYMENT_SUCCESSFUL', 'SHIPPED', 'DELIVERED', 'REFUND_PENDING', 'REFUNDED'])

function formatDate(value: string | null) {
  if (!value) {
    return '—'
  }

  return new Intl.DateTimeFormat(undefined, {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(value))
}

function formatHistoryDate(value: string) {
  return new Intl.DateTimeFormat(undefined, {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(value))
}

function formatStatus(status: string) {
  return status
    .toLowerCase()
    .split('_')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ')
}

function formatPaymentReference(reference: string | null, fallback: string) {
  if (!reference) {
    return formatStatus(fallback)
  }

  return reference.length > 24 ? `${reference.slice(0, 24)}...` : reference
}

export default function OrdersPage() {
  const { token } = useAuth()
  const [filters, setFilters] = useState<OrderFilters>({ status: '', fromDate: '', toDate: '', sortBy: 'date', sortDirection: 'desc' })
  const [appliedFilters, setAppliedFilters] = useState<OrderFilters>({ status: '', fromDate: '', toDate: '', sortBy: 'date', sortDirection: 'desc' })
  const [orders, setOrders] = useState<OrderSummary[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [selectedOrderId, setSelectedOrderId] = useState<number | null>(null)
  const [selectedOrder, setSelectedOrder] = useState<OrderDetails | null>(null)
  const [detailsLoading, setDetailsLoading] = useState(false)
  const [detailsError, setDetailsError] = useState('')
  const [cancelReason, setCancelReason] = useState('')
  const [canceling, setCanceling] = useState(false)

  const loadOrders = useCallback(
    async (nextFilters: OrderFilters) => {
      setLoading(true)
      setError('')

      try {
        const data = await listOrders(token, nextFilters)
        setOrders(data)
        setSelectedOrderId((current) => {
          if (data.length === 0) {
            return null
          }
          return current && data.some((order) => order.id === current) ? current : data[0].id
        })
      } catch (loadError) {
        setError(loadError instanceof Error ? loadError.message : 'Could not load your orders.')
      } finally {
        setLoading(false)
      }
    },
    [token],
  )

  useEffect(() => {
    void loadOrders(appliedFilters)
  }, [appliedFilters, loadOrders])

  useEffect(() => {
    if (!selectedOrderId) {
      setSelectedOrder(null)
      return
    }

    let active = true
    setDetailsLoading(true)
    setDetailsError('')

    getOrder(token, selectedOrderId)
      .then((data) => {
        if (active) {
          setSelectedOrder(data)
        }
      })
      .catch((loadError) => {
        if (active) {
          setDetailsError(loadError instanceof Error ? loadError.message : 'Could not load order details.')
        }
      })
      .finally(() => {
        if (active) {
          setDetailsLoading(false)
        }
      })

    return () => {
      active = false
    }
  }, [selectedOrderId, token])

  const handleFilterSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setAppliedFilters(filters)
  }

  const handleCancelOrder = async () => {
    if (!selectedOrder) {
      return
    }

    setCanceling(true)
    setDetailsError('')

    try {
      const updatedOrder = await cancelOrder(token, selectedOrder.id, cancelReason.trim() || undefined)
      setSelectedOrder(updatedOrder)
      setCancelReason('')
      await loadOrders(appliedFilters)
    } catch (cancelError) {
      setDetailsError(cancelError instanceof Error ? cancelError.message : 'Could not cancel the order.')
    } finally {
      setCanceling(false)
    }
  }

  const selectedSummary = useMemo(
    () => orders.find((order) => order.id === selectedOrderId) ?? null,
    [orders, selectedOrderId],
  )

  return (
    <main className="orders-page">
      <section className="orders-header-card">
        <p className="eyebrow">Your account</p>
        <h1>Orders</h1>
        <p className="orders-intro">Review your purchases, follow status updates, and cancel eligible orders.</p>

        <form className="orders-filters" onSubmit={handleFilterSubmit}>
          <label className="form-field" htmlFor="order-status-filter">
            Status
            <select
              id="order-status-filter"
              value={filters.status ?? ''}
              onChange={(event) => setFilters((current) => ({ ...current, status: event.target.value as OrderStatus | '' }))}
            >
              <option value="">All statuses</option>
              {orderStatuses.map((status) => (
                <option key={status.value} value={status.value}>
                  {status.label}
                </option>
              ))}
            </select>
          </label>

          <label className="form-field" htmlFor="order-from-date">
            From
            <input
              id="order-from-date"
              type="date"
              value={filters.fromDate ?? ''}
              onChange={(event) => setFilters((current) => ({ ...current, fromDate: event.target.value }))}
            />
          </label>

          <label className="form-field" htmlFor="order-to-date">
            To
            <input
              id="order-to-date"
              type="date"
              value={filters.toDate ?? ''}
              onChange={(event) => setFilters((current) => ({ ...current, toDate: event.target.value }))}
            />
          </label>

          <label className="form-field" htmlFor="order-sort-by">
            Sort by
            <select
              id="order-sort-by"
              value={filters.sortBy ?? 'date'}
              onChange={(event) => setFilters((current) => ({ ...current, sortBy: event.target.value as OrderSortBy }))}
            >
              <option value="date">Date</option>
              <option value="status">Status</option>
            </select>
          </label>

          <label className="form-field" htmlFor="order-sort-direction">
            Direction
            <select
              id="order-sort-direction"
              value={filters.sortDirection ?? 'desc'}
              onChange={(event) => setFilters((current) => ({ ...current, sortDirection: event.target.value as SortDirection }))}
            >
              <option value="desc">Descending</option>
              <option value="asc">Ascending</option>
            </select>
          </label>

          <div className="orders-filter-actions">
            <Button type="submit">Apply filters</Button>
            <Button
              type="button"
              variant="secondary"
              onClick={() => {
                const clearedFilters: OrderFilters = { status: '', fromDate: '', toDate: '', sortBy: 'date', sortDirection: 'desc' }
                setFilters(clearedFilters)
                setAppliedFilters(clearedFilters)
              }}
            >
              Clear
            </Button>
          </div>
        </form>
      </section>

      <div className="orders-layout">
        <section className="orders-list-card">
          <div className="orders-section-heading">
            <h2>Order history</h2>
            {!loading && <span>{orders.length} found</span>}
          </div>

          {error && <p className="error-message">{error}</p>}

          {loading ? (
            <p>Loading your orders...</p>
          ) : orders.length === 0 ? (
            <p>You do not have any orders matching those filters yet.</p>
          ) : (
            <ul className="orders-list">
              {orders.map((order) => (
                <li key={order.id}>
                  <button
                    type="button"
                    className={`order-list-item ${order.id === selectedOrderId ? 'selected' : ''}`}
                    onClick={() => setSelectedOrderId(order.id)}
                  >
                    <div className="order-list-item-header">
                      <strong className="order-number">{order.orderNumber}</strong>
                      <span className="order-date">{formatHistoryDate(order.createdAt)}</span>
                    </div>
                    <div className="order-list-item-summary">
                      <span className={`order-status-pill status-${order.status.toLowerCase()}`}>{formatStatus(order.status)}</span>
                      <strong className="order-total">
                        {order.currency} {order.total.toFixed(2)}
                      </strong>
                    </div>
                    <p className="order-list-item-meta">
                      {order.itemCount} item{order.itemCount === 1 ? '' : 's'}
                      {order.trackingNumber ? ` • Tracking ${order.trackingNumber}` : ''}
                    </p>
                  </button>
                </li>
              ))}
            </ul>
          )}
        </section>

        <section className="orders-details-card">
          <div className="orders-section-heading">
            <h2>Order details</h2>
            {selectedSummary && <span className="selected-order-number">{selectedSummary.orderNumber}</span>}
          </div>

          {detailsError && <p className="error-message">{detailsError}</p>}

          {!selectedOrderId ? (
            <p>Select an order to view its details.</p>
          ) : detailsLoading ? (
            <p>Loading order details...</p>
          ) : !selectedOrder ? (
            <p>Order details are unavailable.</p>
          ) : (
            <div className="orders-details">
              <div className="orders-overview-grid">
                <article>
                  <h3>Status</h3>
                  <div className={`order-status-pill status-${selectedOrder.status.toLowerCase()}`}>
                    {formatStatus(selectedOrder.status)}
                  </div>
                </article>
                <article>
                  <h3>Placed</h3>
                  <p>{formatDate(selectedOrder.placedAt ?? selectedOrder.createdAt)}</p>
                </article>
                <article>
                  <h3>Total</h3>
                  <p>
                    {selectedOrder.currency} {selectedOrder.total.toFixed(2)}
                  </p>
                </article>
                <article>
                  <h3>Payment</h3>
                  <p
                    className="payment-reference"
                    title={selectedOrder.paymentReference ?? formatStatus(selectedOrder.paymentMethod)}
                  >
                    {formatPaymentReference(selectedOrder.paymentReference, selectedOrder.paymentMethod)}
                  </p>
                </article>
              </div>

              <section className="orders-subsection">
                <h3>Items</h3>
                <ul className="orders-items-list">
                  {selectedOrder.items.map((item) => (
                    <li key={item.productId}>
                      <div className="orders-item-details">
                        <span>
                          {item.productName} × {item.quantity}
                        </span>
                        {reviewableOrderStatuses.has(selectedOrder.status) && (
                          <Link className="orders-review-link" to={`/products/${item.productId}`}>
                            Leave a review
                          </Link>
                        )}
                      </div>
                      <strong>
                        {selectedOrder.currency} {item.lineTotal.toFixed(2)}
                      </strong>
                    </li>
                  ))}
                </ul>
              </section>

              <section className="orders-subsection">
                <h3>Shipping</h3>
                <p>
                  {selectedOrder.shippingFirstName} {selectedOrder.shippingLastName}
                  <br />
                  {selectedOrder.shippingAddressLine1}
                  {selectedOrder.shippingAddressLine2 ? `, ${selectedOrder.shippingAddressLine2}` : ''}
                  <br />
                  {selectedOrder.shippingCity}, {selectedOrder.shippingPostalCode}
                  <br />
                  {selectedOrder.shippingCountryCode}
                </p>
                {selectedOrder.estimatedDeliveryFrom && selectedOrder.estimatedDeliveryTo && (
                  <p>
                    Estimated delivery: {selectedOrder.estimatedDeliveryFrom} - {selectedOrder.estimatedDeliveryTo}
                  </p>
                )}
              </section>

              <section className="orders-subsection">
                <h3>Tracking</h3>
                {selectedOrder.shipments.length === 0 ? (
                  <p>Tracking details have not been assigned yet.</p>
                ) : (
                  <ul className="orders-timeline-list">
                    {selectedOrder.shipments.map((shipment, index) => (
                      <li key={`${shipment.trackingNumber ?? shipment.status}-${index}`}>
                        <strong>{formatStatus(shipment.status)}</strong>
                        <span>
                          {shipment.carrier ? `${shipment.carrier} • ` : ''}
                          {shipment.trackingNumber ?? 'Tracking pending'}
                        </span>
                        <span>
                          {shipment.deliveredAt
                            ? `Delivered ${formatDate(shipment.deliveredAt)}`
                            : shipment.estimatedDeliveryAt
                              ? `Estimated delivery ${formatDate(shipment.estimatedDeliveryAt)}`
                              : shipment.shippedAt
                                ? `Shipped ${formatDate(shipment.shippedAt)}`
                                : 'Awaiting dispatch'}
                        </span>
                      </li>
                    ))}
                  </ul>
                )}
              </section>

              <section className="orders-subsection">
                <h3>Status updates</h3>
                <ul className="orders-timeline-list">
                  {selectedOrder.statusHistory.map((entry, index) => (
                    <li key={`${entry.status}-${entry.createdAt}-${index}`}>
                      <strong>{formatStatus(entry.status)}</strong>
                      <span>{entry.note || 'Status updated.'}</span>
                      <span>{formatDate(entry.createdAt)}</span>
                    </li>
                  ))}
                </ul>
              </section>

              <section className="orders-subsection">
                <h3>Refunds</h3>
                {selectedOrder.refunds.length === 0 ? (
                  <p>No refunds have been requested for this order.</p>
                ) : (
                  <ul className="orders-timeline-list">
                    {selectedOrder.refunds.map((refund, index) => (
                      <li key={`${refund.createdAt}-${index}`}>
                        <strong>{formatStatus(refund.status)}</strong>
                        <span>
                          {selectedOrder.currency} {refund.amount.toFixed(2)}
                          {refund.providerRefundId ? ` • ${refund.providerRefundId}` : ''}
                        </span>
                        <span>{refund.reason || 'Customer requested cancellation.'}</span>
                      </li>
                    ))}
                  </ul>
                )}
              </section>

              {selectedOrder.canCancel && (
                <section className="orders-subsection">
                  <h3>Cancel order</h3>
                  <label className="form-field" htmlFor="cancel-reason">
                    Reason (optional)
                    <textarea
                      id="cancel-reason"
                      value={cancelReason}
                      onChange={(event) => setCancelReason(event.target.value)}
                      rows={3}
                    />
                  </label>
                  <Button type="button" variant="secondary" disabled={canceling} onClick={() => void handleCancelOrder()}>
                    {canceling ? 'Canceling...' : 'Cancel order'}
                  </Button>
                </section>
              )}
            </div>
          )}
        </section>
      </div>
    </main>
  )
}
