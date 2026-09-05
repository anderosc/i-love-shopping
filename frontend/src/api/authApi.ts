import { apiUrl } from '../config/apiconfig'

type ApiResponse = {
  token?: string
  message?: string
  error?: string
}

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
  const response = await fetch(apiUrl(path), {
    method: 'POST',
    headers: body ? { 'Content-Type': 'application/json' } : undefined,
    credentials: 'include',
    body: body ? JSON.stringify(body) : undefined,
  })
  const data = await readResponse(response)

  if (!response.ok) {
    throw new Error(data.error || data.message || 'Request failed')
  }

  return data
}

export function login(email: string, password: string) {
  return post('/auth/login', { email, password })
}

export function register(email: string, password: string, repeatedPassword: string) {
  return post('/api/users/register', { email, password, repeatedPassword })
}

export function logout() {
  return post('/auth/logout')
}

export function googleLoginUrl() {
  return apiUrl('/oauth2/authorization/google?prompt=select_account')
}
