import { useCallback, useEffect, useMemo, useState } from 'react'
import type { ReactNode } from 'react'
import { CartContext } from './cartContextStore'
import { useAuth } from './useAuth'
import { addCartItem, clearCart as clearCartRequest, getCart, removeCartItem, updateCartItem } from '../api/cartApi'
import type { Cart } from '../types/cart'

const emptyCart: Cart = { id: null, currency: 'EUR', items: [], subtotal: 0, expiresAt: null }

type CartProviderProps = {
  children: ReactNode
}

export function CartProvider({ children }: CartProviderProps) {
  const { authReady, token } = useAuth()
  const [cart, setCart] = useState<Cart>(emptyCart)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  const refreshCart = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      setCart(await getCart(token))
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not load the cart.')
    } finally {
      setLoading(false)
    }
  }, [token])

  useEffect(() => {
    if (!authReady) return
    void refreshCart()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [authReady, token])

  const addItem = useCallback(
    async (productId: number, quantity = 1) => {
      setError('')
      try {
        setCart(await addCartItem(token, productId, quantity))
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Could not add the item to the cart.')
        throw err
      }
    },
    [token],
  )

  const updateItem = useCallback(
    async (productId: number, quantity: number) => {
      setError('')
      try {
        setCart(await updateCartItem(token, productId, quantity))
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Could not update the cart item.')
        throw err
      }
    },
    [token],
  )

  const removeItem = useCallback(
    async (productId: number) => {
      setError('')
      try {
        setCart(await removeCartItem(token, productId))
      } catch (err) {
        setError(err instanceof Error ? err.message : 'Could not remove the cart item.')
        throw err
      }
    },
    [token],
  )

  const clearCart = useCallback(async () => {
    setError('')
    try {
      await clearCartRequest(token)
      setCart(emptyCart)
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Could not clear the cart.')
      throw err
    }
  }, [token])

  const itemCount = useMemo(
    () => cart.items.reduce((total, item) => total + item.quantity, 0),
    [cart.items],
  )

  return (
    <CartContext.Provider
      value={{ cart, itemCount, loading, error, refreshCart, addItem, updateItem, removeItem, clearCart }}
    >
      {children}
    </CartContext.Provider>
  )
}
