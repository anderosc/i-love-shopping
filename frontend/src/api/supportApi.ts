import { apiFetch } from '../config/apiconfig'

export interface SupportTicketInput {
  email: string
  subject: string
  message: string
}

export interface SupportTicketResult {
  id: number
  email: string
  subject: string
  message: string
  status: string
  createdAt: string
}

export async function submitSupportTicket(input: SupportTicketInput): Promise<SupportTicketResult> {
  const response = await apiFetch('/api/support/contact', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(input),
  })

  if (!response.ok) {
    const message = await response.text()
    throw new Error(message || `Support request failed (${response.status}).`)
  }

  return response.json() as Promise<SupportTicketResult>
}