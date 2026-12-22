import { api } from '../api/client'
import type { Quest } from '../api/types'

const QUEUE_KEY = 'sidequest.pendingSteps'
const ACTIVE_KEY = 'sidequest.activeQuest'

interface PendingStep {
  questId: number
  nr: number
  done: boolean
}

function read<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(key)
    return raw ? (JSON.parse(raw) as T) : fallback
  } catch {
    return fallback
  }
}

function write(key: string, value: unknown) {
  try {
    if (value === null) localStorage.removeItem(key)
    else localStorage.setItem(key, JSON.stringify(value))
  } catch {
    /* Speicher nicht verfügbar */
  }
}

export function pendingSteps(questId: number): PendingStep[] {
  return read<PendingStep[]>(QUEUE_KEY, []).filter((p) => p.questId === questId)
}

/** Merkt sich einen Haken, der wegen fehlender Verbindung noch nicht gespeichert wurde. */
export function queueStep(questId: number, nr: number, done: boolean) {
  const queue = read<PendingStep[]>(QUEUE_KEY, []).filter((p) => !(p.questId === questId && p.nr === nr))
  queue.push({ questId, nr, done })
  write(QUEUE_KEY, queue)
}

/** Sendet gemerkte Haken nach. Liefert die aktualisierte Quest, falls etwas gesendet wurde. */
export async function flushSteps(questId: number): Promise<Quest | null> {
  let latest: Quest | null = null
  for (const step of pendingSteps(questId)) {
    try {
      latest = await api.setStep(step.questId, step.nr, step.done)
    } catch (e) {
      if ((e as { isNetwork?: boolean }).isNetwork) throw e
      // Quest ist nicht mehr aktiv o. Ä.: Eintrag verwerfen
    }
    write(QUEUE_KEY, read<PendingStep[]>(QUEUE_KEY, []).filter((p) => !(p.questId === step.questId && p.nr === step.nr)))
  }
  return latest
}

/** Wendet noch nicht gesendete Haken auf eine Quest an. */
export function withPendingSteps(quest: Quest): Quest {
  const pending = pendingSteps(quest.id)
  if (pending.length === 0) return quest
  return {
    ...quest,
    steps: quest.steps.map((s) => {
      const p = pending.find((x) => x.nr === s.nr)
      return p ? { ...s, done: p.done } : s
    }),
  }
}

export function cacheActiveQuest(quest: Quest | null) {
  write(ACTIVE_KEY, quest)
}

export function cachedActiveQuest(): Quest | null {
  return read<Quest | null>(ACTIVE_KEY, null)
}
