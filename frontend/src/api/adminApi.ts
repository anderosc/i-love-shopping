import { apiFetch } from '../config/apiconfig'
import type { AdminOrder, AdminProduct, AdminProductInput, AdminReview, AdminUser, DeliveryOption, DeliveryOptionInput, ProductImportJob } from '../types/admin'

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
    throw new Error(message || `Admin request failed (${response.status}).`)
  }

  if (response.status === 204) {
    return undefined as T
  }

  return response.json() as Promise<T>
}

export function getAdminDeliveryOptions(token: string): Promise<DeliveryOption[]> {
  return request('/api/admin/delivery-options', token)
}

export function getAdminProducts(token: string): Promise<AdminProduct[]> {
  return request('/api/admin/products', token)
}

export function createAdminProduct(token: string, payload: AdminProductInput): Promise<AdminProduct> {
  return request('/api/admin/products', token, {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function updateAdminProduct(token: string, id: number, payload: AdminProductInput): Promise<AdminProduct> {
  return request(`/api/admin/products/${id}`, token, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export function deleteAdminProduct(token: string, id: number): Promise<void> {
  return request(`/api/admin/products/${id}`, token, {
    method: 'DELETE',
  })
}

export function createDeliveryOption(token: string, payload: DeliveryOptionInput): Promise<DeliveryOption> {
  return request('/api/admin/delivery-options', token, {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function updateDeliveryOption(token: string, id: string, payload: DeliveryOptionInput): Promise<DeliveryOption> {
  return request(`/api/admin/delivery-options/${id}`, token, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export function deleteDeliveryOption(token: string, id: string): Promise<void> {
  return request(`/api/admin/delivery-options/${id}`, token, {
    method: 'DELETE',
  })
}

export function getAdminOrders(token: string): Promise<AdminOrder[]> {
  return request('/api/admin/orders', token)
}

export function updateAdminOrderStatus(token: string, id: number, status: string, note: string): Promise<AdminOrder> {
  return request(`/api/admin/orders/${id}/status`, token, {
    method: 'PUT',
    body: JSON.stringify({ status, note }),
  })
}

export function getAdminUsers(token: string): Promise<AdminUser[]> {
  return request('/api/admin/users', token)
}

export function getAdminRoles(token: string): Promise<string[]> {
  return request('/api/admin/roles', token)
}

export function updateAdminUserRoles(token: string, id: number, roles: string[]): Promise<AdminUser> {
  return request(`/api/admin/users/${id}/roles`, token, {
    method: 'PUT',
    body: JSON.stringify({ roles }),
  })
}

export function getAdminReviews(token: string): Promise<AdminReview[]> {
  return request('/api/admin/reviews', token)
}

export function deleteAdminReview(token: string, id: number): Promise<void> {
  return request(`/api/admin/reviews/${id}`, token, {
    method: 'DELETE',
  })
}

export async function importAdminProducts(token: string, file: File): Promise<ProductImportJob> {
  const formData = new FormData()
  formData.append('file', file)

  const response = await apiFetch('/api/admin/products/import', {
    method: 'POST',
    headers: token ? { Authorization: `Bearer ${token}` } : undefined,
    body: formData,
  })

  if (!response.ok) {
    const message = await response.text()
    throw new Error(message || `Product import failed (${response.status}).`)
  }

  return response.json() as Promise<ProductImportJob>
}

export function getAdminProductImportJobs(token: string): Promise<ProductImportJob[]> {
  return request('/api/admin/product-import-jobs', token)
}