import { apiFetch } from '../config/apiconfig'
import type { AdminOrder, AdminProduct, AdminProductInput, AdminRefund, AdminRefundInput, AdminReview, AdminUser, DeliveryOption, DeliveryOptionInput, ProductImportJob } from '../types/admin'
import type { Category, ProductImage } from '../types/catalog'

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

  const text = await response.text()
  if (!text) {
    return undefined as T
  }

  return JSON.parse(text) as T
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

export function approveAdminReview(token: string, id: number): Promise<void> {
  return request(`/api/admin/reviews/${id}/approve`, token, {
    method: 'PUT',
  })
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

export function getAdminProductImages(token: string, productId: number): Promise<ProductImage[]> {
  return request(`/api/product-images/product/${productId}`, token)
}

export interface ProductImageUploadInput {
  productId: number
  image: File
  altText?: string
  sortOrder?: number
  primaryImage?: boolean
}

export async function uploadAdminProductImage(token: string, payload: ProductImageUploadInput): Promise<ProductImage> {
  const formData = new FormData()
  formData.append('productId', String(payload.productId))
  formData.append('image', payload.image)
  if (payload.altText) formData.append('altText', payload.altText)
  if (payload.sortOrder !== undefined) formData.append('sortOrder', String(payload.sortOrder))
  if (payload.primaryImage !== undefined) formData.append('primaryImage', String(payload.primaryImage))

  const response = await apiFetch('/api/product-images', {
    method: 'POST',
    headers: token ? { Authorization: `Bearer ${token}` } : undefined,
    body: formData,
  })

  if (!response.ok) {
    const message = await response.text()
    throw new Error(message || `Image upload failed (${response.status}).`)
  }

  return response.json() as Promise<ProductImage>
}

export function deleteAdminProductImage(token: string, id: number): Promise<void> {
  return request(`/api/product-images/${id}`, token, {
    method: 'DELETE',
  })
}

export interface CategoryInput {
  parentId: number | null
  name: string
  slug: string
  description: string
  active: boolean
}

export function getAdminCategories(token: string): Promise<Category[]> {
  return request('/api/categories', token)
}

export function createAdminCategory(token: string, payload: CategoryInput): Promise<Category> {
  return request('/api/categories', token, {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}

export function updateAdminCategory(token: string, id: number, payload: CategoryInput): Promise<Category> {
  return request(`/api/categories/${id}`, token, {
    method: 'PUT',
    body: JSON.stringify(payload),
  })
}

export function deleteAdminCategory(token: string, id: number): Promise<void> {
  return request(`/api/categories/${id}`, token, {
    method: 'DELETE',
  })
}

export function getAdminRefunds(token: string): Promise<AdminRefund[]> {
  return request('/api/admin/refunds', token)
}

export function createAdminRefund(token: string, orderId: number, payload: AdminRefundInput): Promise<AdminRefund> {
  return request(`/api/admin/orders/${orderId}/refunds`, token, {
    method: 'POST',
    body: JSON.stringify(payload),
  })
}