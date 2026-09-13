import { apiUrl } from '../config/apiconfig'
import type { CheckoutRequest, Order } from '../types/order'

async function request<T>(path: string, token: string, options?: RequestInit): Promise<T> {
  const response = await fetch(apiUrl(path), {
    credentials: 'include',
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

export function createPaymentIntent(token: string): Promise<PaymentIntent> {
  return request('/api/payments/intent', token, { method: 'POST' })
}

export function getOrder(token: string, id: number): Promise<Order> {
  return request(`/api/orders/${id}`, token)
}
