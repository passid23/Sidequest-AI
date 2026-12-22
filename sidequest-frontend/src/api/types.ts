export type Interest =
  | 'NATUR'
  | 'ESSEN'
  | 'KULTUR'
  | 'SPORT'
  | 'KREATIV'
  | 'FOTOGRAFIE'
  | 'SOZIALES'
  | 'STADT'
export type Mobility = 'ZU_FUSS' | 'FAHRRAD' | 'OEFFIS' | 'AUTO'
export type Mood = 'ENTSPANNT' | 'ABENTEUERLUSTIG' | 'GESELLIG' | 'KREATIV' | 'AKTIV'
export type Setting = 'EGAL' | 'DRINNEN' | 'DRAUSSEN'
export type QuestStatus = 'VORGESCHLAGEN' | 'ABGELEHNT' | 'AKTIV' | 'ABGESCHLOSSEN' | 'ABGEBROCHEN'
export type RejectReason = 'ZU_TEUER' | 'ZU_WEIT' | 'ZU_LANG' | 'KEINE_LUST' | 'KENNE_ICH'
export type RatingTag = 'SUPER_IDEE' | 'ZU_TEUER' | 'ZU_LANG' | 'ORT_GESCHLOSSEN' | 'ZU_WEIT'

export interface AuthResponse {
  token: string
  userId: number
  displayName: string
  onboardingDone: boolean
}

export interface Preferences {
  interests: Interest[]
  mobility: Mobility[]
  defaultBudget: number
}

export interface Me {
  userId: number
  displayName: string
  email: string
  onboardingDone: boolean
  preferences: Preferences
  totalXp: number
  level: number
}

export interface Profile {
  displayName: string
  level: number
  totalXp: number
  levelStartXp: number
  nextLevelXp: number
  questsTotal: number
  questsThisWeek: number
  weekStreak: number
  favoriteCategory: string | null
}

export interface Weather {
  temperature: number
  description: string
  raining: boolean
  sunset: string | null
  text: string
}

export interface GeoResult {
  lat: number
  lon: number
  label: string
}

export interface QuestRequest {
  lat: number
  lon: number
  timeMinutes: number
  budgetPerPerson: number
  groupSize: number
  mood: Mood
  setting: Setting
}

export interface QuestStep {
  nr: number
  text: string
  done: boolean
}

export interface Quest {
  id: number
  searchId: number
  status: QuestStatus
  title: string
  description: string
  place: {
    id: string
    name: string
    category: Interest
    categoryLabel: string
    typeLabel: string
    lat: number
    lon: number
    distanceMeters: number
  }
  durationMinutes: number
  costPerPerson: number
  difficulty: number
  setting: Setting
  xp: number
  groupSize: number
  weather: { available: boolean; text: string | null; rainWarning: boolean }
  steps: QuestStep[]
  createdAt: string
  startedAt: string | null
  endedAt: string | null
  rating: { stars: number; tags: RatingTag[]; comment: string | null } | null
}

export interface RejectResponse {
  searchId: number
  rejectedCount: number
  maxRejections: number
  limitReached: boolean
}

export interface CompleteResponse {
  xpEarned: number
  totalXp: number
  level: number
  levelUp: boolean
  levelStartXp: number
  nextLevelXp: number
}

export interface ActiveResponse {
  quest: Quest | null
  autoEndedTitle: string | null
}

export interface HistoryItem {
  id: number
  title: string
  date: string
  placeName: string
  status: 'ABGESCHLOSSEN' | 'ABGEBROCHEN'
  xpEarned: number
  stars: number | null
}

export interface HistoryPage {
  items: HistoryItem[]
  hasMore: boolean
}
