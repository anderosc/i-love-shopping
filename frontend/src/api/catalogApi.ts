import { apiFetch } from '../config/apiconfig'
import type { Brand, Category, Product, ProductImage, ProductReviews, Review } from '../types/catalog'

export async function getCategories(): Promise<Category[]> {
  const response = await apiFetch('/api/categories')
  if (!response.ok) {
    throw new Error(`Failed to load categories (${response.status})`)
  }
  return response.json()
}

export async function getBrands(): Promise<Brand[]> {
  const response = await apiFetch('/api/brands')
  if (!response.ok) {
    throw new Error(`Failed to load brands (${response.status})`)
  }
  return response.json()
}

export interface ProductSearchParams {
  query?: string
  categoryId?: number
  brand?: string
  minPrice?: number
  maxPrice?: number
  inStock?: boolean
  sortBy?: string
  sortDirection?: string
}

export async function getProducts(params?: ProductSearchParams): Promise<Product[]> {
  const searchParams = new URLSearchParams()
  if (params?.query) searchParams.append('query', params.query)
  if (params?.categoryId) searchParams.append('categoryId', params.categoryId.toString())
  if (params?.brand) searchParams.append('brand', params.brand)
  if (params?.minPrice !== undefined && params.minPrice !== null) searchParams.append('minPrice', params.minPrice.toString())
  if (params?.maxPrice !== undefined && params.maxPrice !== null) searchParams.append('maxPrice', params.maxPrice.toString())
  if (params?.inStock !== undefined && params.inStock !== null) searchParams.append('inStock', params.inStock.toString())
  if (params?.sortBy) searchParams.append('sortBy', params.sortBy)
  if (params?.sortDirection) searchParams.append('sortDirection', params.sortDirection)

  const queryString = searchParams.toString()
  const endpoint = queryString ? `/api/products?${queryString}` : '/api/products'

  const response = await apiFetch(endpoint)
  if (!response.ok) {
    throw new Error(`Failed to load products (${response.status})`)
  }
  return response.json()
}

export async function getProductImages(): Promise<ProductImage[]> {
  const response = await apiFetch('/api/product-images')
  if (!response.ok) {
    throw new Error(`Failed to load product images (${response.status})`)
  }
  return response.json()
}

export async function getProductById(id: number | string): Promise<Product> {
  const response = await apiFetch(`/api/products/${id}`)
  if (!response.ok) {
    if (response.status === 404) {
      throw new Error('Product not found.')
    }
    throw new Error(`Failed to load product (${response.status})`)
  }
  return response.json()
}

export async function getProductBySlug(slug: string): Promise<Product> {
  const response = await apiFetch(`/api/products/slug/${slug}`)
  if (!response.ok) {
    if (response.status === 404) {
      throw new Error('Product not found.')
    }
    throw new Error(`Failed to load product (${response.status})`)
  }
  return response.json()
}

export async function getProductImagesByProductId(productId: number | string): Promise<ProductImage[]> {
  const response = await apiFetch(`/api/product-images/product/${productId}`)
  if (!response.ok) {
    throw new Error(`Failed to load product images (${response.status})`)
  }
  return response.json()
}

export async function getProductReviews(productId: number | string): Promise<ProductReviews> {
  const response = await apiFetch(`/api/products/${productId}/reviews`)
  if (!response.ok) {
    throw new Error(`Failed to load reviews (${response.status})`)
  }
  return response.json()
}

export async function submitProductReview(
  token: string,
  productId: number | string,
  review: { rating: number; body: string },
): Promise<Review> {
  const response = await apiFetch(`/api/products/${productId}/reviews`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: JSON.stringify(review),
  })

  if (!response.ok) {
    const message = await response.text()
    throw new Error(message || `Failed to submit review (${response.status})`)
  }

  return response.json()
}

export async function markReviewHelpful(
  token: string,
  productId: number | string,
  reviewId: number | string,
): Promise<Review> {
  const response = await apiFetch(`/api/products/${productId}/reviews/${reviewId}/helpful`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
  })

  if (!response.ok) {
    const message = await response.text()
    throw new Error(message || `Failed to vote on review (${response.status})`)
  }

  return response.json()
}
