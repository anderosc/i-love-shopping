const backendUrl = import.meta.env.VITE_BACKEND_URL

if (!backendUrl) {
  throw new Error('VITE_BACKEND_URL is not configured')
}

export const config = {
  backendUrl: backendUrl.replace(/\/$/, ''),
} as const

export function apiUrl(path: string) {
  return `${config.backendUrl}${path.startsWith('/') ? path : `/${path}`}`
}

export function mediaUrl(url: string | null | undefined) {
  if (!url) return undefined
  return /^https?:\/\//i.test(url) ? url : apiUrl(url)
}
