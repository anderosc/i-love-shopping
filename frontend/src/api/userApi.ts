import { apiUrl } from '../config/apiconfig'

export async function getCurrentUserName(token: string) {
  const response = await fetch(apiUrl('/api/users/hello'), {
    credentials: 'include',
    headers: token ? { Authorization: `Bearer ${token}` } : undefined,
  })

  if (!response.ok) {
    throw new Error('Could not load the user name.')
  }

  return response.text()
}
