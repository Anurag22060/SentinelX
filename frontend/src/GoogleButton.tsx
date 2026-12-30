import { useEffect, useRef, useState } from 'react'
import { http } from './api'

declare global {
  interface Window {
    google?: {
      accounts: {
        id: {
          initialize: (options: { client_id: string; callback: (r: { credential: string }) => void }) => void
          renderButton: (parent: HTMLElement, options: Record<string, unknown>) => void
        }
      }
    }
  }
}

const SCRIPT = 'https://accounts.google.com/gsi/client'

/** Google's own sign-in button. Renders nothing unless the API has a client id configured. */
export default function GoogleButton({ onCredential }: { onCredential: (credential: string) => void }) {
  const [clientId, setClientId] = useState<string | null>(null)
  const [failed, setFailed] = useState(false)
  const holder = useRef<HTMLDivElement>(null)
  const callback = useRef(onCredential)
  callback.current = onCredential

  useEffect(() => {
    http.get<{ googleClientId: string | null }>('/auth/config').then((r) => setClientId(r.data.googleClientId)).catch(() => {})
  }, [])

  useEffect(() => {
    if (!clientId) return
    const render = () => {
      if (!window.google || !holder.current) return
      window.google.accounts.id.initialize({ client_id: clientId, callback: (r) => callback.current(r.credential) })
      window.google.accounts.id.renderButton(holder.current, { theme: 'outline', size: 'large', width: 320, text: 'signin_with' })
    }
    if (window.google) return render()
    const script = document.createElement('script')
    script.src = SCRIPT
    script.async = true
    script.onload = render
    script.onerror = () => { setFailed(true); script.remove() }
    document.head.appendChild(script)
    return () => { script.onload = null }
  }, [clientId])

  if (!clientId) return null
  return (
    <div data-testid="google-signin" className="flex flex-col items-center gap-2">
      <span className="text-xs text-muted">or</span>
      <div ref={holder} />
      {failed && <p className="m-0 text-xs text-muted">Google sign-in could not be loaded. Use your password.</p>}
    </div>
  )
}
