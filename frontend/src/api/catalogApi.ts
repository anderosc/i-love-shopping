import { apiUrl } from '../config/apiconfig'
import type { Category, Product, ProductImage } from '../types/catalog'

export async function getCategories(): Promise<Category[]> {
  const response = await fetch(apiUrl('/api/categories'))
  if (!response.ok) {
    throw new Error(`Failed to load categories (${response.status})`)
  }
  return response.json()
}

export async function getProducts(): Promise<Product[]> {
  const response = await fetch(apiUrl('/api/products'))
  if (!response.ok) {
    throw new Error(`Failed to load products (${response.status})`)
  }
  return response.json()
}

export async function getProductImages(): Promise<ProductImage[]> {
  const response = await fetch(apiUrl('/api/product-images'))
  if (!response.ok) {
    throw new Error(`Failed to load product images (${response.status})`)
  }
  return response.json()
}

export async function getProductById(id: number | string): Promise<Product> {
  const response = await fetch(apiUrl(`/api/products/${id}`))
  if (!response.ok) {
    if (response.status === 404) {
      throw new Error('Product not found.')
    }
    throw new Error(`Failed to load product (${response.status})`)
  }
  return response.json()
}

export async function getProductBySlug(slug: string): Promise<Product> {
  const response = await fetch(apiUrl(`/api/products/slug/${slug}`))
  if (!response.ok) {
    if (response.status === 404) {
      throw new Error('Product not found.')
    }
    throw new Error(`Failed to load product (${response.status})`)
  }
  return response.json()
}

export async function getProductImagesByProductId(productId: number | string): Promise<ProductImage[]> {
  const response = await fetch(apiUrl(`/api/product-images/product/${productId}`))
  if (!response.ok) {
    throw new Error(`Failed to load product images (${response.status})`)
  }
  return response.json()
}
