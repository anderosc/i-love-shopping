import { useEffect, useRef } from 'react'

declare global {
  interface Window {
    grecaptcha?: {
      render: (
        container: HTMLElement | string,
        parameters: {
          sitekey: string
          callback?: (token: string) => void
          'expired-callback'?: () => void
          'error-callback'?: () => void
          theme?: 'light' | 'dark'
        }
      ) => number
      reset: (widgetId?: number) => void
      getResponse: (widgetId?: number) => string
    }
  }
}

type ReCaptchaProps = {
  siteKey: string
  onChange: (token: string | null) => void
  theme?: 'light' | 'dark'
}

export default function ReCaptcha({ siteKey, onChange, theme = 'light' }: ReCaptchaProps) {
  const containerRef = useRef<HTMLDivElement | null>(null)
  const widgetIdRef = useRef<number | null>(null)

  useEffect(() => {
    let intervalId: number | undefined

    const initRecaptcha = () => {
      if (window.grecaptcha && containerRef.current && widgetIdRef.current === null) {
        try {
          widgetIdRef.current = window.grecaptcha.render(containerRef.current, {
            sitekey: siteKey,
            callback: (token: string) => {
              onChange(token)
            },
            'expired-callback': () => {
              onChange(null)
            },
            'error-callback': () => {
              onChange(null)
            },
            theme,
          })
          if (intervalId) clearInterval(intervalId)
        } catch {
          // If already rendered or not ready yet
        }
      }
    }

    if (window.grecaptcha) {
      initRecaptcha()
    } else {
      intervalId = window.setInterval(() => {
        if (window.grecaptcha) {
          initRecaptcha()
        }
      }, 300)
    }

    return () => {
      if (intervalId) clearInterval(intervalId)
    }
  }, [siteKey, onChange, theme])

  return (
    <div style={{ margin: '1rem 0', display: 'flex', justifyContent: 'center' }}>
      <div ref={containerRef} />
    </div>
  )
}
