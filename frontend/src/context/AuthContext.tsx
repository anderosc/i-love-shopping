import { useCallback, useEffect, useState } from 'react'
import type { ReactNode } from 'react'
import { AuthContext } from './authContextStore'
import { logout as logoutRequest } from '../api/authApi'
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
    }
  }, [])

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
