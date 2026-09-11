declare global {
  interface Window {
    grecaptcha?: {
      ready: (callback: () => void) => void
      execute: (siteKey: string, options: { action: string }) => Promise<string>
    }
  }
}

export async function executeRecaptcha(action = 'register'): Promise<string | null> {
  const siteKey = import.meta.env.VITE_RECAPTCHA_SITE_KEY
  if (!siteKey) {
    console.warn('VITE_RECAPTCHA_SITE_KEY is not configured')
    return null
  }

  return new Promise((resolve) => {
    if (!window.grecaptcha) {
      console.warn('grecaptcha not found on window')
      resolve(null)
      return
    }

    window.grecaptcha.ready(async () => {
      try {
        const token = await window.grecaptcha!.execute(siteKey, { action })
        resolve(token)
      } catch (err) {
        console.error('Failed to execute reCAPTCHA v3:', err)
        resolve(null)
      }
    })
  })
}

