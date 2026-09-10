export interface CartItem {
  id: number
  productId: number
  productName: string
  productSlug: string
  productPrice: number
  productImageUrl: string | null
  quantity: number
  stockQuantity: number
  createdAt?: string
  updatedAt?: string
}

export interface Cart {
  id: number | null
  currency: string
  items: CartItem[]
  subtotal: number
  expiresAt: string | null
}

export type CartContextValue = {
  cart: Cart
  itemCount: number
  loading: boolean
  error: string
  refreshCart: () => Promise<void>
  addItem: (productId: number, quantity?: number) => Promise<void>
  updateItem: (productId: number, quantity: number) => Promise<void>
  removeItem: (productId: number) => Promise<void>
  clearCart: () => Promise<void>
}
