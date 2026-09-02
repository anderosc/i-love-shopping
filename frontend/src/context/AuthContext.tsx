import { useCallback, useEffect, useState } from 'react'
import type { ReactNode } from 'react'
import { AuthContext } from './authContextStore'
import { apiUrl } from '../config/apiconfig'

const TOKEN_KEY = 'shopping_auth_token'

type AuthProviderProps = {
  children: ReactNode
}

export function AuthProvider({ children }: AuthProviderProps) {
  const [token, setToken] = useState(() => localStorage.getItem(TOKEN_KEY) ?? '')
  const [isAuthenticated, setIsAuthenticated] = useState(() => {
    const hasToken = Boolean(localStorage.getItem(TOKEN_KEY))
    const isGoogleLogin = new URLSearchParams(window.location.search).get('auth') === 'google'

    return hasToken || isGoogleLogin
  })
  const [userName, setUserName] = useState('')
  const [userError, setUserError] = useState('')
  const [checkingUser, setCheckingUser] = useState(false)

  const login = useCallback((newToken?: string) => {
    if (newToken) {
      localStorage.setItem(TOKEN_KEY, newToken)
      setToken(newToken)
    }
    setIsAuthenticated(true)
  }, [])

  useEffect(() => {
    const isGoogleLogin = new URLSearchParams(window.location.search).get('auth') === 'google'

    if (isGoogleLogin) {
      window.history.replaceState({}, document.title, '/')
    }
  }, [])

  const logout = useCallback(async () => {
    try {
      await fetch(apiUrl('/auth/logout'), {
        method: 'POST',
        credentials: 'include',
      })
    } finally {
      localStorage.removeItem(TOKEN_KEY)
      setToken('')
      setIsAuthenticated(false)
      setUserName('')
      setUserError('')
    }
  }, [])

  const checkUser = useCallback(async () => {
    setCheckingUser(true)
    setUserError('')

    try {
      const response = await fetch(apiUrl('/api/users/hello'), {
        credentials: 'include',
        headers: token ? { Authorization: `Bearer ${token}` } : undefined,
      })

      if (!response.ok) {
        throw new Error('Could not load the user name.')
      }

      setUserName(await response.text())
    } catch (error) {
      setUserError(error instanceof Error ? error.message : 'Could not load the user name.')
    } finally {
      setCheckingUser(false)
    }
  }, [token])

  return (
    <AuthContext.Provider
      value={{
        isAuthenticated,
        token,
        userName,
        userError,
        checkingUser,
        login,
        logout,
        checkUser,
      }}
    >
      {children}
    </AuthContext.Provider>
  )
}
