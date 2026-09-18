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
  const [roles, setRoles] = useState<string[]>([])
  const [isAuthenticated, setIsAuthenticated] = useState(false)
  const [authReady, setAuthReady] = useState(false)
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
      .finally(() => {
        if (isGoogleLogin) {
          window.history.replaceState({}, document.title, '/')
        }
        setAuthReady(true)
      })
  }, [])

  useEffect(() => {
    if (!token) {
      setRoles([])
      return
    }

    try {
      const encodedPayload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
      const padding = '='.repeat((4 - (encodedPayload.length % 4)) % 4)
      const payload = JSON.parse(atob(`${encodedPayload}${padding}`)) as { authorities?: string[] }
      setRoles(Array.isArray(payload.authorities) ? payload.authorities.filter((value): value is string => typeof value === 'string') : [])
    } catch {
      setRoles([])
    }
  }, [token])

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
      setRoles([])
      setIsAuthenticated(false)
      setUserName('')
      setUserError('')
    }
  }, [])

  const hasRole = useCallback((role: string) => roles.includes(role), [roles])
  const isAdmin = hasRole('ROLE_ADMIN')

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
        roles,
        isAdmin,
        userName,
        userError,
        checkingUser,
        login,
        logout,
        checkUser,
        hasRole,
      }}
    >
      {children}
    </AuthContext.Provider>
  )
}
