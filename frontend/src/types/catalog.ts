export interface Category {
  id: number
  parentId: number | null
  name: string
  slug: string
  description: string
  active: boolean
  createdAt?: string
  updatedAt?: string
}

export interface Brand {
  id: number
  name: string
  slug: string
  description: string
  logoUrl: string | null
  createdAt?: string
  updatedAt?: string
}

export interface Product {
  id: number
  categoryId: number
  brandId: string | null
  brand?: string | null
  name: string
  slug: string
  sku: string
  description: string
  price: number
  rating?: number | null
  stockQuantity: number
  weightKg?: number | null
  weightLb?: number | null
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
  id: number
  productId: number
  imageUrl: string
  altText: string | null
  sortOrder: number
  primaryImage: boolean
  createdAt?: string
}
