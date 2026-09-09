import { apiUrl } from '../config/apiconfig'
import type { Address, AddressInput } from '../types/address'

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
    throw new Error(message || `Address request failed (${response.status}).`)
  }

  const text = await response.text()
  return (text ? JSON.parse(text) : undefined) as T
}

export function getAddresses(token: string): Promise<Address[]> {
  return request('/api/addresses', token)
}

export function createAddress(token: string, input: AddressInput): Promise<Address> {
  return request('/api/addresses', token, { method: 'POST', body: JSON.stringify(input) })
}
