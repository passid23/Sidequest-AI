import { useEffect, useState } from 'react'
import { api, toApiError } from '../../api/client'
import {
  DIFFICULTY,
  RATING_TAGS,
  REJECT_REASONS,
  formatCost,
  formatDistance,
  formatDuration,
  formatXp,
  mapsUrl,
  routeUrl,
} from '../../api/labels'
import type { CompleteResponse, Quest, RatingTag, RejectReason } from '../../api/types'
import { Alert, BottomSheet, Button, ChipGroup, FieldError, LevelBar, Stars } from '../../components/ui'

export function QuestCard({ quest, showSteps = true }: { quest: Quest; showSteps?: boolean }) {
  return (
    <article className="quest-card">
      <header className="quest-card-head">
        <span className={`difficulty difficulty-${quest.difficulty}`} title="Schwierigkeit">
          {DIFFICULTY[quest.difficulty]}
        </span>
        <h2>{quest.title}</h2>
      </header>
      <p className="quest-desc">{quest.description}</p>
      <ul className="quest-facts">
        <li>
          <span aria-hidden="true">📍</span>
          <span>
            <b>{quest.place.name}</b> · {formatDistance(quest.place.distanceMeters)}
          </span>
        </li>
        <li>
          <span aria-hidden="true">⏱</span>
          <span>ca. {formatDuration(quest.durationMinutes)}</span>
        </li>
        <li>
          <span aria-hidden="true">💶</span>
          <span>{formatCost(quest.costPerPerson)} pro Person</span>
        </li>
      </ul>
      {showSteps && (
        <ol className="quest-steps">
          {quest.steps.map((s) => (
            <li key={s.nr}>{s.text}</li>
          ))}
        </ol>
      )}
      <footer className="quest-card-foot">
        <span className={`weather-note ${quest.weather.rainWarning ? 'weather-warn' : ''}`}>
          {quest.weather.rainWarning
            ? '☔ Achtung: Es regnet gerade.'
            : quest.weather.available
              ? `🌤 ${quest.weather.text}`
              : 'Wetterdaten nicht verfügbar'}
        </span>
        <span className="xp-badge">+{formatXp(quest.xp)} XP</span>
      </footer>
    </article>
  )
}

export function RejectSheet({ onReject, onClose, loading }: { onReject: (reason: RejectReason | null) => void; onClose: () => void; loading: boolean }) {
  const [reason, setReason] = useState<RejectReason | null>(null)
  return (
    <BottomSheet title="Warum nicht?" onClose={onClose}>
      <ChipGroup
        label="Grund"
        options={REJECT_REASONS}
        selected={reason ? [reason] : []}
        onToggle={(v) => setReason((r) => (r === v ? null : v))}
      />
      <div className="sheet-actions">
        <Button onClick={() => onReject(reason)} loading={loading}>
          Neue Quest
        </Button>
        <Button variant="ghost" onClick={() => onReject(null)} disabled={loading}>
          Überspringen
        </Button>
      </div>
    </BottomSheet>
  )
}

function elapsed(startedAt: string, now: number): string {
  const total = Math.max(0, Math.floor((now - new Date(startedAt).getTime()) / 1000))
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${pad(Math.floor(total / 3600))}:${pad(Math.floor((total % 3600) / 60))}:${pad(total % 60)}`
}

export function ActiveQuestView({
  quest,
  offline,
  onToggleStep,
  onComplete,
  onCancel,
}: {
  quest: Quest
  offline: boolean
  onToggleStep: (nr: number, done: boolean) => void
  onComplete: () => void
  onCancel: () => Promise<void>
}) {
  const [now, setNow] = useState(() => Date.now())
  const [confirmCancel, setConfirmCancel] = useState(false)
  const [cancelling, setCancelling] = useState(false)
  const [cancelError, setCancelError] = useState<string | null>(null)

  useEffect(() => {
    const timer = window.setInterval(() => setNow(Date.now()), 1000)
    return () => window.clearInterval(timer)
  }, [])

  const done = quest.steps.filter((s) => s.done).length
  const total = quest.steps.length

  const cancel = async () => {
    setCancelling(true)
    setCancelError(null)
    try {
      await onCancel()
    } catch (e) {
      setCancelError(toApiError(e).message)
      setCancelling(false)
    }
  }

  return (
    <section className="active-quest">
      {offline && <Alert kind="warning">Offline – wird gespeichert, sobald du wieder online bist.</Alert>}
      <p className="eyebrow">Aktive Quest</p>
      <h1>{quest.title}</h1>
      <p className="active-place">
        📍 {quest.place.name} ·{' '}
        <a href={routeUrl(quest.place.lat, quest.place.lon)} target="_blank" rel="noreferrer">
          Route öffnen
        </a>
      </p>

      <div className="timer" aria-label="Vergangene Zeit">
        {quest.startedAt ? elapsed(quest.startedAt, now) : '00:00:00'}
      </div>

      <div className="step-progress">
        <p>
          {done} von {total} Schritten erledigt
        </p>
        <div className="progress">
          <div className="progress-fill" style={{ width: `${(done / total) * 100}%` }} />
        </div>
      </div>

      <ul className="checklist">
        {quest.steps.map((s) => (
          <li key={s.nr}>
            <label className={s.done ? 'checked' : ''}>
              <input type="checkbox" checked={s.done} onChange={(e) => onToggleStep(s.nr, e.target.checked)} />
              <span className="checkbox" aria-hidden="true" />
              <span className="check-text">{s.text}</span>
            </label>
          </li>
        ))}
      </ul>

      <Button className="btn-big" disabled={done < total} onClick={onComplete}>
        Quest abschließen
      </Button>
      <button type="button" className="link-btn link-danger" onClick={() => setConfirmCancel(true)}>
        Quest abbrechen
      </button>

      {confirmCancel && (
        <div className="dialog-backdrop" onClick={() => !cancelling && setConfirmCancel(false)}>
          <div className="dialog" role="alertdialog" aria-modal="true" onClick={(e) => e.stopPropagation()}>
            <p>Willst du die Quest wirklich abbrechen? Du bekommst dafür keine XP.</p>
            {cancelError && <FieldError message={cancelError} />}
            <div className="dialog-actions">
              <Button variant="danger" onClick={() => void cancel()} loading={cancelling}>
                Abbrechen
              </Button>
              <Button variant="secondary" onClick={() => setConfirmCancel(false)} disabled={cancelling}>
                Weiter spielen
              </Button>
            </div>
          </div>
        </div>
      )}
    </section>
  )
}

export function CompleteSheet({ quest, onClose, onCompleted }: { quest: Quest; onClose: () => void; onCompleted: (r: CompleteResponse) => void }) {
  const [stars, setStars] = useState(0)
  const [tags, setTags] = useState<RatingTag[]>([])
  const [comment, setComment] = useState('')
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<{ message: string; retry: boolean } | null>(null)

  const submit = async () => {
    if (stars === 0 || saving) return
    setSaving(true)
    setError(null)
    try {
      onCompleted(await api.complete(quest.id, stars, tags, comment.trim()))
    } catch (e) {
      const err = toApiError(e)
      if (err.code === 'TOO_FAST' || err.code === 'STEPS_OPEN' || err.status === 400) {
        setError({ message: err.message, retry: false })
      } else {
        setError({ message: 'Speichern fehlgeschlagen', retry: true })
      }
    } finally {
      setSaving(false)
    }
  }

  return (
    <BottomSheet title="Quest geschafft! Wie war’s?" onClose={() => !saving && onClose()}>
      {error && (
        <Alert action={error.retry ? <Button variant="secondary" onClick={() => void submit()} loading={saving}>Erneut versuchen</Button> : undefined}>
          {error.message}
        </Alert>
      )}
      <div className="field center">
        <Stars value={stars} onChange={setStars} />
      </div>
      <div className="field">
        <span className="label">Was hat (nicht) gepasst?</span>
        <ChipGroup
          label="Was hat (nicht) gepasst?"
          options={RATING_TAGS}
          selected={tags}
          onToggle={(v) => setTags((t) => (t.includes(v) ? t.filter((x) => x !== v) : [...t, v]))}
        />
      </div>
      <div className="field">
        <label htmlFor="comment">Kommentar</label>
        <textarea id="comment" rows={3} maxLength={300} value={comment} onChange={(e) => setComment(e.target.value)} />
        <p className="counter-hint">{comment.length} / 300</p>
      </div>
      <Button className="btn-big" onClick={() => void submit()} disabled={stars === 0} loading={saving}>
        Bewerten und abschließen
      </Button>
    </BottomSheet>
  )
}

export function SuccessScreen({ result, onDone }: { result: CompleteResponse; onDone: () => void }) {
  return (
    <section className="success">
      <div className="success-burst" aria-hidden="true">
        ✦
      </div>
      <p className="success-xp">+{formatXp(result.xpEarned)} XP</p>
      {result.levelUp && <p className="level-up">Level {result.level} erreicht!</p>}
      <LevelBar totalXp={result.totalXp} levelStartXp={result.levelStartXp} nextLevelXp={result.nextLevelXp} level={result.level} />
      <Button className="btn-big" onClick={onDone}>
        Zurück zur Startseite
      </Button>
    </section>
  )
}

export function MapsLink({ quest }: { quest: Quest }) {
  return (
    <a className="maps-link" href={mapsUrl(quest.place.lat, quest.place.lon)} target="_blank" rel="noreferrer">
      In Google Maps öffnen ↗
    </a>
  )
}
