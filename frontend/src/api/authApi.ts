import { apiFetch, apiUrl, initializeCsrfToken } from '../config/apiconfig'

type ApiResponse = {
  token?: string
  accessToken?: string
  requiresTwoFactor?: boolean
  requiresAdminTwoFactor?: boolean
  challengeToken?: string
  message?: string
  error?: string
}

let refreshRequest: Promise<ApiResponse> | null = null

async function readResponse(response: Response): Promise<ApiResponse> {
  const text = await response.text()

  if (!text) {
    return {}
  }

  try {
    return JSON.parse(text) as ApiResponse
  } catch {
    return { error: text }
  }
}

async function post(path: string, body?: unknown): Promise<ApiResponse> {
  const response = await apiFetch(path, {
    method: 'POST',
    headers: body ? { 'Content-Type': 'application/json' } : undefined,
    body: body ? JSON.stringify(body) : undefined,
  })
  const data = await readResponse(response)

  if (!response.ok) {
    throw new Error(data.error || data.message || 'Request failed')
  }

  return data
}

export async function login(email: string, password: string) {
  const data = await post('/auth/login', { email, password })
  await initializeCsrfToken()

  return {
    ...data,
    token: data.token ?? data.accessToken,
  }
}

export function refreshAccessToken() {
  if (!refreshRequest) {
    refreshRequest = post('/auth/refresh').finally(() => {
      refreshRequest = null
    })
  }

  return refreshRequest.then((data) => ({
    ...data,
    token: data.token ?? data.accessToken,
  }))
}

export async function verifyTwoFactorLogin(challengeToken: string, code: string) {
  const response = await apiFetch('/2fa/login/verify', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Authorization: `Bearer ${challengeToken}`,
    },
    body: JSON.stringify({ code }),
  })
  const data = await readResponse(response)

  if (!response.ok) {
    throw new Error(data.error || data.message || 'Could not verify the authenticator code.')
  }

  return {
    ...data,
    token: data.token ?? data.accessToken,
  }
}

export function register(email: string, password: string, repeatedPassword: string, captchaToken?: string) {
  return post('/api/users/register', { email, password, repeatedPassword, captchaToken })
}


export function logout() {
  return post('/auth/logout')
}

export function googleLoginUrl() {
  return apiUrl('/oauth2/authorization/google?prompt=select_account')
}
