export type PaymentMethod = 'card' | 'paypal' | 'cod'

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
  paymentMethod: PaymentMethod
  cardNumber?: string
  cardExpiry?: string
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
  status: string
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
  createdAt: string
}
