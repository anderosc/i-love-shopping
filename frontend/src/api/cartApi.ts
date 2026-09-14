import { apiFetch } from '../config/apiconfig'
import type { Cart } from '../types/cart'

async function request(path: string, token: string, options?: RequestInit): Promise<Cart> {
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
    throw new Error(message || `Cart request failed (${response.status}).`)
  }

  return response.json() as Promise<Cart>
}

export function getCart(token: string): Promise<Cart> {
  return request('/api/cart', token)
}

export function addCartItem(token: string, productId: number, quantity = 1): Promise<Cart> {
  return request('/api/cart/items', token, {
    method: 'POST',
    body: JSON.stringify({ productId, quantity }),
  })
}

export function updateCartItem(token: string, productId: number, quantity: number): Promise<Cart> {
  return request(`/api/cart/items/${productId}`, token, {
    method: 'PUT',
    body: JSON.stringify({ quantity }),
  })
}

export function removeCartItem(token: string, productId: number): Promise<Cart> {
  return request(`/api/cart/items/${productId}`, token, { method: 'DELETE' })
}

export async function clearCart(token: string): Promise<void> {
  const response = await apiFetch('/api/cart', {
    method: 'DELETE',
    headers: token ? { Authorization: `Bearer ${token}` } : undefined,
  })

  if (!response.ok) {
    const message = await response.text()
    throw new Error(message || `Cart request failed (${response.status}).`)
  }
}
