import axios, { AxiosError } from 'axios'
import type {
  ActiveResponse,
  AuthResponse,
  CompleteResponse,
  GeoResult,
  HistoryPage,
  Me,
  Preferences,
  Profile,
  Quest,
  QuestRequest,
  RatingTag,
  RejectReason,
  RejectResponse,
  Weather,
} from './types'

const TOKEN_KEY = 'sidequest.token'

export const CONNECTION_ERROR = 'Verbindung fehlgeschlagen. Bitte versuche es später erneut.'

/** Fehler mit dem deutschen Text vom Backend (oder dem Verbindungsfehler). */
export class ApiError extends Error {
  status: number
  code?: string
  fieldErrors: Record<string, string>

  constructor(message: string, status: number, code?: string, fieldErrors: Record<string, string> = {}) {
    super(message)
    this.status = status
    this.code = code
    this.fieldErrors = fieldErrors
  }

  /** Keine Antwort vom Server (offline oder Server nicht erreichbar). */
  get isNetwork() {
    return this.status === 0
  }
}

export const tokenStore = {
  get: () => {
    try {
      return localStorage.getItem(TOKEN_KEY)
    } catch {
      return null
    }
  },
  set: (token: string) => {
    try {
      localStorage.setItem(TOKEN_KEY, token)
    } catch {
      /* Speicher nicht verfügbar */
    }
  },
  clear: () => {
    try {
      localStorage.removeItem(TOKEN_KEY)
    } catch {
      /* Speicher nicht verfügbar */
    }
  },
}

/** Wird von der App gesetzt, um bei abgelaufener Anmeldung zur Anmeldeseite zu wechseln. */
let onUnauthorized: () => void = () => {}
export function setUnauthorizedHandler(handler: () => void) {
  onUnauthorized = handler
}

const http = axios.create({ baseURL: '/api', timeout: 30_000 })

http.interceptors.request.use((config) => {
  const token = tokenStore.get()
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

http.interceptors.response.use(
  (response) => response,
  (error: AxiosError<{ message?: string; code?: string; fieldErrors?: Record<string, string> }>) => {
    const response = error.response
    if (!response) {
      return Promise.reject(new ApiError(CONNECTION_ERROR, 0))
    }
    const data = response.data ?? {}
    const isAuthCall = error.config?.url?.startsWith('/auth/')
    if (response.status === 401 && !isAuthCall) {
      tokenStore.clear()
      onUnauthorized()
    }
    // Der Vite-Proxy liefert 500/502/504 ohne JSON, wenn das Backend nicht läuft
    const message = data.message ?? (response.status >= 500 ? CONNECTION_ERROR : 'Etwas ist schiefgelaufen.')
    return Promise.reject(new ApiError(message, response.status, data.code, data.fieldErrors ?? {}))
  },
)

export const api = {
  register: (displayName: string, email: string, password: string) =>
    http.post<AuthResponse>('/auth/register', { displayName, email, password }).then((r) => r.data),
  login: (email: string, password: string) =>
    http.post<AuthResponse>('/auth/login', { email, password }).then((r) => r.data),

  me: () => http.get<Me>('/users/me').then((r) => r.data),
  savePreferences: (preferences: Preferences) =>
    http.put<Me>('/users/me/preferences', preferences).then((r) => r.data),
  profile: () => http.get<Profile>('/users/me/profile').then((r) => r.data),

  weather: (lat: number, lon: number) => http.get<Weather>('/weather', { params: { lat, lon } }).then((r) => r.data),
  geocode: (q: string) => http.get<GeoResult>('/geocode', { params: { q } }).then((r) => r.data),

  generate: (request: QuestRequest | { searchId: number }) =>
    http.post<Quest>('/quests/generate', request, { timeout: 120_000 }).then((r) => r.data),
  reject: (id: number, reason: RejectReason | null) =>
    http.post<RejectResponse>(`/quests/${id}/reject`, { reason }).then((r) => r.data),
  start: (id: number) => http.post<Quest>(`/quests/${id}/start`).then((r) => r.data),
  setStep: (id: number, nr: number, done: boolean) =>
    http.patch<Quest>(`/quests/${id}/steps/${nr}`, { done }).then((r) => r.data),
  cancel: (id: number) => http.post<Quest>(`/quests/${id}/cancel`).then((r) => r.data),
  complete: (id: number, stars: number, tags: RatingTag[], comment: string) =>
    http.post<CompleteResponse>(`/quests/${id}/complete`, { stars, tags, comment }).then((r) => r.data),
  active: () => http.get<ActiveResponse>('/quests/active').then((r) => r.data),
  history: (status: string, page: number) =>
    http.get<HistoryPage>('/quests/history', { params: { status, page } }).then((r) => r.data),
  quest: (id: number) => http.get<Quest>(`/quests/${id}`).then((r) => r.data),
}

export function toApiError(e: unknown): ApiError {
  return e instanceof ApiError ? e : new ApiError('Etwas ist schiefgelaufen.', -1)
}
