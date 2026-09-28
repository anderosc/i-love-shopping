import type { OrderStatus, OrderStatusHistoryEntry } from './order'

export interface DeliveryOption {
  id: string
  name: string
  description: string | null
  price: number
  estimatedDaysMin: number
  estimatedDaysMax: number
  active: boolean
  createdAt: string
  updatedAt: string
}

export interface DeliveryOptionInput {
  name: string
  description: string
  price: number
  estimatedDaysMin: number
  estimatedDaysMax: number
  active: boolean
}

export interface AdminOrder {
  id: number
  orderNumber: string
  userEmail: string
  status: OrderStatus
  currency: string
  total: number
  estimatedDeliveryFrom: string | null
  estimatedDeliveryTo: string | null
  statusHistory: OrderStatusHistoryEntry[]
  createdAt: string
  placedAt: string | null
  cancelledAt: string | null
}

export interface AdminUser {
  id: number
  email: string
  firstName: string | null
  lastName: string | null
  enabled: boolean
  roles: string[]
  createdAt: string | null
  updatedAt: string | null
}

export interface AdminProduct {
  id: number
  categoryId: number
  brand: string | null
  name: string
  slug: string
  sku: string
  description: string
  price: number
  rating: number | null
  stockQuantity: number
  active: boolean
  createdAt?: string
  updatedAt?: string
}

export interface AdminProductInput {
  categoryId: number
  brand: string
  name: string
  slug: string
  sku: string
  description: string
  price: number
  rating: number
  stockQuantity: number
  active: boolean
}

export interface AdminReview {
  id: number
  productId: number
  productName: string
  reviewerEmail: string
  reviewerName: string
  rating: number
  body: string
  helpfulVotes: number
  createdAt: string
  updatedAt: string
}

export interface ProductImportJob {
  id: number
  filename: string
  format: string
  status: string
  totalRows: number | null
  successfulRows: number | null
  failedRows: number | null
  errorReport: string | null
  createdAt: string
  startedAt: string | null
  completedAt: string | null
}

export interface AdminRefund {
  id: number
  orderId: number
  orderNumber: string
  userEmail: string | null
  orderStatus: string
  currency: string
  amount: number
  reason: string | null
  status: string
  providerRefundId: string | null
  createdBy: string | null
  createdAt: string
  processedAt: string | null
}

export interface AdminRefundInput {
  amount: number | null
  reason: string
}