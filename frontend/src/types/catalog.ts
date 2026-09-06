export interface Category {
  id: string
  parentId: string | null
  name: string
  slug: string
  description: string
  active: boolean
  createdAt?: string
  updatedAt?: string
}

export interface Product {
  id: string
  categoryId: string
  brandId: string | null
  name: string
  slug: string
  sku: string
  description: string
  price: number
  stockQuantity: number
  weightKg?: number | null
  lengthCm?: number | null
  widthCm?: number | null
  heightCm?: number | null
  lengthIn?: number | null
  widthIn?: number | null
  heightIn?: number | null
  active: boolean
  createdAt?: string
  updatedAt?: string
}

export interface ProductImage {
  id: string
  productId: string
  imageUrl: string
  altText: string | null
  sortOrder: number
  primaryImage: boolean
  createdAt?: string
}
