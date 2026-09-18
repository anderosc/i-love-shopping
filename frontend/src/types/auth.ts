export type AuthMode = 'login' | 'register'

export type AuthContextValue = {
  isAuthenticated: boolean
  authReady: boolean
  token: string
  roles: string[]
  isAdmin: boolean
  userName: string
  userError: string
  checkingUser: boolean
  login: (token?: string) => void
  logout: () => Promise<void>
  checkUser: () => Promise<void>
  hasRole: (role: string) => boolean
}
