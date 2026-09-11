import { apiUrl } from '../config/apiconfig'

type ApiResponse = {
  message?: string
  error?: string
  resetToken?: string
}

async function request(path: string, options: RequestInit): Promise<ApiResponse> {
  const response = await fetch(apiUrl(path), options)
  const text = await response.text()
  let data: ApiResponse = {}

  if (text) {
    try {
      data = JSON.parse(text) as ApiResponse
    } catch {
      data = { error: text }
    }
  }

  if (!response.ok) {
    throw new Error(data.error || data.message || 'Request failed')
  }

  return data
}

export function requestPasswordReset(email: string) {
  return request('/forgotpassword/verify', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email }),
  })
}

export function verifyPasswordResetCode(email: string, code: number) {
  return request(`/forgotpassword/veryfyotp/${code}/${encodeURIComponent(email)}`, {
    method: 'POST',
  })
}

export function changePassword(email: string, password: string, repeatPassword: string, resetToken: string) {
  return request(`/forgotpassword/changepassword/${encodeURIComponent(email)}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ password, repeatPassword, resetToken }),
  })
}
