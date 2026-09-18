import { apiFetch } from '../config/apiconfig'
import type { CheckoutRequest, DeliveryOption, Order, OrderDetails, OrderFilters, OrderSummary } from '../types/order'

async function request<T>(path: string, token: string, options?: RequestInit): Promise<T> {
  const response = await apiFetch(path, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...options?.headers,
    },
  })

  if (!response.ok) {
    const message = await response.text()
    throw new Error(message || `Order request failed (${response.status}).`)
  }

  return response.json() as Promise<T>
}

export function placeOrder(token: string, checkoutRequest: CheckoutRequest): Promise<Order> {
  return request('/api/orders', token, { method: 'POST', body: JSON.stringify(checkoutRequest) })
}

export interface PaymentIntent {
  clientSecret: string
}

export function createPaymentIntent(token: string, shippingMethodId: string): Promise<PaymentIntent> {
  return request('/api/payments/intent', token, {
    method: 'POST',
    body: JSON.stringify({ shippingMethodId }),
  })
}

export function getDeliveryOptions(): Promise<DeliveryOption[]> {
  return apiFetch('/api/delivery-options')
    .then(async (response) => {
      if (!response.ok) {
        const message = await response.text()
        throw new Error(message || `Delivery option request failed (${response.status}).`)
      }
      return response.json() as Promise<DeliveryOption[]>
    })
}

export function listOrders(token: string, filters: OrderFilters = {}): Promise<OrderSummary[]> {
  const params = new URLSearchParams()
  if (filters.status) {
    params.set('status', filters.status)
  }
  if (filters.fromDate) {
    params.set('fromDate', filters.fromDate)
  }
  if (filters.toDate) {
    params.set('toDate', filters.toDate)
  }
  if (filters.sortBy) {
    params.set('sortBy', filters.sortBy)
  }
  if (filters.sortDirection) {
    params.set('sortDirection', filters.sortDirection)
  }
  const query = params.toString()
  return request(`/api/orders${query ? `?${query}` : ''}`, token)
}

export function getOrder(token: string, id: number): Promise<OrderDetails> {
  return request(`/api/orders/${id}`, token)
}

export function cancelOrder(token: string, id: number, reason?: string): Promise<OrderDetails> {
  return request(`/api/orders/${id}/cancel`, token, {
    method: 'POST',
    body: JSON.stringify({ reason }),
  })
}
