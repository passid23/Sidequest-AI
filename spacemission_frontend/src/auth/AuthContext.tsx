import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { api, tokenStore, toApiError } from '../api/client'
import type { AuthResponse, Me } from '../api/types'

interface AuthState {
  /** undefined = wird noch geladen, null = nicht angemeldet */
  me: Me | null | undefined
  loadError: string | null
  signIn: (auth: AuthResponse) => Promise<void>
  signOut: () => void
  refresh: () => Promise<void>
  setMe: (me: Me) => void
}

const AuthContext = createContext<AuthState | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [me, setMe] = useState<Me | null | undefined>(() => (tokenStore.get() ? undefined : null))
  const [loadError, setLoadError] = useState<string | null>(null)

  const refresh = useCallback(async () => {
    if (!tokenStore.get()) {
      setMe(null)
      return
    }
    try {
      setLoadError(null)
      setMe(await api.me())
    } catch (e) {
      const err = toApiError(e)
      if (err.status === 401) setMe(null)
      else setLoadError(err.message)
    }
  }, [])

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect -- Startzustand vom Server laden
    void refresh()
  }, [refresh])

  const signIn = useCallback(async (auth: AuthResponse) => {
    tokenStore.set(auth.token)
    setMe(await api.me())
  }, [])

  const signOut = useCallback(() => {
    tokenStore.clear()
    setMe(null)
  }, [])

  const value = useMemo(
    () => ({ me, loadError, signIn, signOut, refresh, setMe }),
    [me, loadError, signIn, signOut, refresh],
  )
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth außerhalb von AuthProvider')
  return ctx
}
