import { apiUrl } from '../config/apiconfig'

export type UserProfile = {
  id: number
  email: string
  firstName: string | null
  lastName: string | null
  phoneNumber: string | null
}

export type TwoFactorStatus = {
  enabled: boolean
  enabledAt: string | null
}

export type TwoFactorSetup = {
  secret: string
  otpauthUri: string
}

export type TwoFactorActivation = TwoFactorStatus & {
  recoveryCodes: string[]
}

async function requestProfile(token: string, options?: RequestInit): Promise<UserProfile> {
  const response = await fetch(apiUrl('/api/users/hello'), {
    credentials: 'include',
    ...options,
    headers: {
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...options?.headers,
    },
  })

  if (!response.ok) {
    const message = await response.text()
    if (response.status === 401) {
      throw new Error('Your session has expired. Please log in again.')
    }

    throw new Error(message || `Could not load the user profile (${response.status}).`)
  }

  return response.json() as Promise<UserProfile>
}

export async function getUserProfile(token: string) {
  return requestProfile(token)
}

export async function getTwoFactorStatus(token: string): Promise<TwoFactorStatus> {
  const response = await fetch(apiUrl('/2fa/status'), {
    credentials: 'include',
    headers: token ? { Authorization: `Bearer ${token}` } : undefined,
  })

  if (!response.ok) {
    const message = await response.text()
    if (response.status === 401) {
      throw new Error('Your session has expired. Please log in again.')
    }

    throw new Error(message || `Could not load 2FA status (${response.status}).`)
  }

  return response.json() as Promise<TwoFactorActivation>
}

export async function setupTwoFactor(token: string): Promise<TwoFactorSetup> {
  const response = await fetch(apiUrl('/2fa/setup'), {
    method: 'POST',
    credentials: 'include',
    headers: token ? { Authorization: `Bearer ${token}` } : undefined,
  })

  if (!response.ok) {
    const message = await response.text()
    throw new Error(message || `Could not start 2FA setup (${response.status}).`)
  }

  return response.json() as Promise<TwoFactorSetup>
}

export async function verifyTwoFactor(token: string, code: string): Promise<TwoFactorActivation> {
  const response = await fetch(apiUrl('/2fa/verify'), {
    method: 'POST',
    credentials: 'include',
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: JSON.stringify({ code }),
  })

  if (!response.ok) {
    const message = await response.text()
    throw new Error(message || `Could not verify 2FA code (${response.status}).`)
  }

  return response.json() as Promise<TwoFactorActivation>
}

export async function updateUserProfile(token: string, profile: Omit<UserProfile, 'id'>) {
  return requestProfile(token, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(profile),
  })
}

export async function getCurrentUserName(token: string) {
  const profile = await getUserProfile(token)
  return `Hello, ${profile.firstName ?? profile.email}`
}
