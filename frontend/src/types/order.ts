export type PaymentMethod = 'card'

export interface DeliveryOption {
  id: string
  name: string
  description: string | null
  price: number
  estimatedDaysMin: number
  estimatedDaysMax: number
  active: boolean
}

export type OrderSortBy = 'date' | 'status'

export type SortDirection = 'asc' | 'desc'

export type OrderStatus =
  | 'PENDING_PAYMENT'
  | 'PAYMENT_SUCCESSFUL'
  | 'SHIPPED'
  | 'DELIVERED'
  | 'PAYMENT_FAILED'
  | 'CANCELED'
  | 'REFUND_PENDING'
  | 'REFUNDED'

export interface CheckoutAddressInput {
  firstName: string
  lastName: string
  companyName?: string
  addressLine1: string
  addressLine2?: string
  city: string
  state?: string
  postalCode: string
  countryCode: string
  phone?: string
}

export interface CheckoutRequest {
  contactEmail: string
  contactPhone?: string
  addressId?: number
  shippingAddress?: CheckoutAddressInput
  shippingMethodId?: string
  paymentMethod: PaymentMethod
  paymentIntentId?: string
}

export interface OrderItem {
  productId: number
  productName: string
  unitPrice: number
  quantity: number
  lineTotal: number
}

export interface Order {
  id: number
  orderNumber: string
  status: OrderStatus
  currency: string
  total: number
  items: OrderItem[]
  contactEmail: string
  contactPhone: string | null
  shippingFirstName: string
  shippingLastName: string
  shippingCompanyName: string | null
  shippingAddressLine1: string
  shippingAddressLine2: string | null
  shippingCity: string
  shippingState: string | null
  shippingPostalCode: string
  shippingCountryCode: string
  shippingPhone: string | null
  paymentMethod: string
  paymentReference: string | null
  paymentFailureCode: string | null
  paymentFailureMessage: string | null
  estimatedDeliveryFrom: string | null
  estimatedDeliveryTo: string | null
  createdAt: string
  placedAt: string | null
  cancelledAt: string | null
}

export interface OrderSummary {
  id: number
  orderNumber: string
  status: OrderStatus
  currency: string
  total: number
  itemCount: number
  trackingStatus: string | null
  trackingNumber: string | null
  refundStatus: string | null
  canCancel: boolean
  createdAt: string
}

export interface OrderStatusHistoryEntry {
  status: OrderStatus
  note: string | null
  createdAt: string
}

export interface Shipment {
  carrier: string | null
  trackingNumber: string | null
  status: string
  shippedAt: string | null
  estimatedDeliveryAt: string | null
  deliveredAt: string | null
}

export interface Refund {
  amount: number
  status: string
  reason: string | null
  providerRefundId: string | null
  createdAt: string
  processedAt: string | null
}

export interface OrderDetails extends Order {
  subtotal: number
  estimatedDeliveryFrom: string | null
  estimatedDeliveryTo: string | null
  canCancel: boolean
  statusHistory: OrderStatusHistoryEntry[]
  shipments: Shipment[]
  refunds: Refund[]
}

export interface OrderFilters {
  status?: OrderStatus | ''
  fromDate?: string
  toDate?: string
  sortBy?: OrderSortBy | ''
  sortDirection?: SortDirection | ''
}
