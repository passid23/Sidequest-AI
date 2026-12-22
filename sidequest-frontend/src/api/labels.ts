import type { Interest, Mobility, Mood, RatingTag, RejectReason, Setting } from './types'

export const INTERESTS: { value: Interest; label: string }[] = [
  { value: 'NATUR', label: 'Natur & Outdoor' },
  { value: 'ESSEN', label: 'Essen & Trinken' },
  { value: 'KULTUR', label: 'Kultur & Kunst' },
  { value: 'SPORT', label: 'Sport & Bewegung' },
  { value: 'KREATIV', label: 'Kreativ' },
  { value: 'FOTOGRAFIE', label: 'Fotografie' },
  { value: 'SOZIALES', label: 'Soziales' },
  { value: 'STADT', label: 'Stadt entdecken' },
]

export const MOBILITY: { value: Mobility; label: string }[] = [
  { value: 'ZU_FUSS', label: 'Zu Fuß' },
  { value: 'FAHRRAD', label: 'Fahrrad' },
  { value: 'OEFFIS', label: 'Öffis' },
  { value: 'AUTO', label: 'Auto' },
]

export const TIMES: { value: number; label: string }[] = [
  { value: 30, label: '30 Min' },
  { value: 60, label: '1 h' },
  { value: 120, label: '2 h' },
  { value: 180, label: '3 h' },
  { value: 300, label: 'Halber Tag' },
]

export const MOODS: { value: Mood; label: string }[] = [
  { value: 'ENTSPANNT', label: 'Entspannt' },
  { value: 'ABENTEUERLUSTIG', label: 'Abenteuerlustig' },
  { value: 'GESELLIG', label: 'Gesellig' },
  { value: 'KREATIV', label: 'Kreativ' },
  { value: 'AKTIV', label: 'Aktiv' },
]

export const SETTINGS: { value: Setting; label: string }[] = [
  { value: 'EGAL', label: 'Egal' },
  { value: 'DRINNEN', label: 'Drinnen' },
  { value: 'DRAUSSEN', label: 'Draußen' },
]

export const REJECT_REASONS: { value: RejectReason; label: string }[] = [
  { value: 'ZU_TEUER', label: 'Zu teuer' },
  { value: 'ZU_WEIT', label: 'Zu weit weg' },
  { value: 'ZU_LANG', label: 'Dauert zu lange' },
  { value: 'KEINE_LUST', label: 'Keine Lust darauf' },
  { value: 'KENNE_ICH', label: 'Kenne ich schon' },
]

export const RATING_TAGS: { value: RatingTag; label: string }[] = [
  { value: 'SUPER_IDEE', label: 'Super Idee' },
  { value: 'ZU_TEUER', label: 'Zu teuer' },
  { value: 'ZU_LANG', label: 'Zu lang' },
  { value: 'ORT_GESCHLOSSEN', label: 'Ort war geschlossen' },
  { value: 'ZU_WEIT', label: 'Zu weit weg' },
]

export const DIFFICULTY = ['', 'I', 'II', 'III']

export function formatBudget(euro: number): string {
  return euro === 0 ? 'Gratis' : `${euro} €`
}

export function formatCost(euro: number): string {
  if (euro === 0) return 'Gratis'
  return Number.isInteger(euro) ? `${euro} €` : `${euro.toFixed(2).replace('.', ',')} €`
}

export function formatDistance(meters: number): string {
  return meters < 1000 ? `${meters} m` : `${(meters / 1000).toFixed(1).replace('.', ',')} km`
}

export function formatDuration(minutes: number): string {
  if (minutes < 60) return `${minutes} Min`
  const h = Math.floor(minutes / 60)
  const m = minutes % 60
  return m === 0 ? `${h} h` : `${h} h ${m} Min`
}

export function formatXp(xp: number): string {
  return xp.toLocaleString('de-AT')
}

/** TT.MM.JJJJ */
export function formatDate(iso: string): string {
  const d = new Date(iso)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${pad(d.getDate())}.${pad(d.getMonth() + 1)}.${d.getFullYear()}`
}

export function mapsUrl(lat: number, lon: number): string {
  return `https://www.google.com/maps/search/?api=1&query=${lat},${lon}`
}

export function routeUrl(lat: number, lon: number): string {
  return `https://www.google.com/maps/dir/?api=1&destination=${lat},${lon}`
}
