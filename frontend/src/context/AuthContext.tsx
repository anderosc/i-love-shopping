import { useCallback, useEffect, useState } from 'react'
import type { ReactNode } from 'react'
import { AuthContext } from './authContextStore'
import { logout as logoutRequest, refreshAccessToken } from '../api/authApi'
import { getCurrentUserName } from '../api/userApi'

type AuthProviderProps = {
  children: ReactNode
}

export function AuthProvider({ children }: AuthProviderProps) {
  const [token, setToken] = useState('')
  const [isAuthenticated, setIsAuthenticated] = useState(() => {
    const isGoogleLogin = new URLSearchParams(window.location.search).get('auth') === 'google'

    return isGoogleLogin
  })
  const [authReady, setAuthReady] = useState(() =>
    new URLSearchParams(window.location.search).get('auth') === 'google',
  )
  const [userName, setUserName] = useState('')
  const [userError, setUserError] = useState('')
  const [checkingUser, setCheckingUser] = useState(false)

  const login = useCallback((newToken?: string) => {
    if (newToken) {
      setToken(newToken)
    }
    setIsAuthenticated(true)
  }, [])

  useEffect(() => {
    const isGoogleLogin = new URLSearchParams(window.location.search).get('auth') === 'google'

    if (isGoogleLogin) {
      window.history.replaceState({}, document.title, '/')
      setAuthReady(true)
      return
    }

    refreshAccessToken()
      .then((data) => {
        if (data.token) {
          setToken(data.token)
          setIsAuthenticated(true)
        }
      })
      .catch(() => {
        setToken('')
        setIsAuthenticated(false)
      })
      .finally(() => {
        setAuthReady(true)
      })
  }, [])

  useEffect(() => {
    if (!token) {
      return
    }

    let expiresAt: number
    try {
      const encodedPayload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
      const payload = JSON.parse(atob(encodedPayload)) as { exp?: number }
      if (!payload.exp) {
        return
      }
      expiresAt = payload.exp * 1000
    } catch {
      return
    }

    const refreshDelay = Math.max(expiresAt - Date.now() - 1000, 0)
    const timer = window.setTimeout(() => {
      refreshAccessToken()
        .then((data) => {
          if (!data.token) {
            throw new Error('Refresh did not return an access token.')
          }
          setToken(data.token)
          setIsAuthenticated(true)
        })
        .catch(() => {
          setToken('')
          setIsAuthenticated(false)
        })
    }, refreshDelay)

    return () => window.clearTimeout(timer)
  }, [token])

  const logout = useCallback(async () => {
    try {
      await logoutRequest()
    } finally {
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
      setUserName(await getCurrentUserName(token))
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
        authReady,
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
