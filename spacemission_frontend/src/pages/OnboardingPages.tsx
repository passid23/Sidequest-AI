import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api, toApiError } from '../api/client'
import { INTERESTS, MOBILITY } from '../api/labels'
import type { Interest, Mobility, Preferences } from '../api/types'
import { useAuth } from '../auth/AuthContext'
import { Alert, BudgetSlider, Button, ChipGroup, FieldError } from '../components/ui'

const DEFAULTS: Preferences = {
  interests: INTERESTS.map((i) => i.value),
  mobility: ['ZU_FUSS', 'OEFFIS'],
  defaultBudget: 10,
}

const SELECT_ONE = 'Bitte wähle mindestens eine Option.'

function toggle<T>(list: T[], value: T): T[] {
  return list.includes(value) ? list.filter((v) => v !== value) : [...list, value]
}

/** Speichern mit Fehlerbehandlung "Erneut versuchen". */
function useSavePreferences(onSaved: () => void) {
  const { setMe } = useAuth()
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [lastAttempt, setLastAttempt] = useState<Preferences | null>(null)

  const save = async (prefs: Preferences) => {
    setSaving(true)
    setError(null)
    setLastAttempt(prefs)
    try {
      setMe(await api.savePreferences(prefs))
      onSaved()
    } catch (e) {
      const err = toApiError(e)
      setError(err.isNetwork ? 'Deine Auswahl konnte nicht gespeichert werden.' : err.message)
    } finally {
      setSaving(false)
    }
  }
  return { save, saving, error, retry: () => lastAttempt && save(lastAttempt) }
}

export function OnboardingPage() {
  const navigate = useNavigate()
  const [step, setStep] = useState(1)
  const [interests, setInterests] = useState<Interest[]>([])
  const [mobility, setMobility] = useState<Mobility[]>([])
  const [budget, setBudget] = useState(10)
  const { save, saving, error, retry } = useSavePreferences(() => navigate('/', { replace: true }))

  const stepValid = step === 1 ? interests.length > 0 : step === 2 ? mobility.length > 0 : true

  const next = () => {
    if (!stepValid) return
    if (step < 3) setStep(step + 1)
    else void save({ interests, mobility, defaultBudget: budget })
  }

  return (
    <main className="onboarding">
      <div className="onboarding-top">
        <span className="onboarding-step">Schritt {step} von 3</span>
        <button type="button" className="link-btn" onClick={() => void save(DEFAULTS)} disabled={saving}>
          Überspringen
        </button>
      </div>
      <div className="progress" aria-hidden="true">
        <div className="progress-fill" style={{ width: `${(step / 3) * 100}%` }} />
      </div>

      {error && (
        <Alert action={<Button variant="secondary" onClick={() => void retry()} loading={saving}>Erneut versuchen</Button>}>
          {error}
        </Alert>
      )}

      <section className="onboarding-body">
        {step === 1 && (
          <>
            <h1>Was interessiert dich?</h1>
            <p className="muted">Wähle alles, worauf du Lust hast. Du kannst das später im Profil ändern.</p>
            <ChipGroup label="Interessen" options={INTERESTS} selected={interests} onToggle={(v) => setInterests((l) => toggle(l, v))} />
          </>
        )}
        {step === 2 && (
          <>
            <h1>Wie bist du unterwegs?</h1>
            <p className="muted">Danach richtet sich, wie weit weg deine Quests sein dürfen.</p>
            <ChipGroup label="Verkehrsmittel" options={MOBILITY} selected={mobility} onToggle={(v) => setMobility((l) => toggle(l, v))} />
          </>
        )}
        {step === 3 && (
          <>
            <h1>Wie viel willst du meistens ausgeben?</h1>
            <p className="muted">Standard-Budget pro Person und Quest.</p>
            <BudgetSlider value={budget} onChange={setBudget} />
          </>
        )}
        {!stepValid && <FieldError message={SELECT_ONE} />}
      </section>

      <div className="onboarding-actions">
        {step > 1 && (
          <Button variant="secondary" onClick={() => setStep(step - 1)} disabled={saving}>
            Zurück
          </Button>
        )}
        <Button onClick={next} disabled={!stepValid} loading={saving && step === 3}>
          {step === 3 ? 'Los geht’s' : 'Weiter'}
        </Button>
      </div>
    </main>
  )
}

export function PreferencesPage() {
  const { me } = useAuth()
  const navigate = useNavigate()
  const initial = me?.preferences ?? DEFAULTS
  const [interests, setInterests] = useState<Interest[]>(initial.interests)
  const [mobility, setMobility] = useState<Mobility[]>(initial.mobility)
  const [budget, setBudget] = useState(initial.defaultBudget)
  const { save, saving, error, retry } = useSavePreferences(() => navigate('/profil'))
  const valid = interests.length > 0 && mobility.length > 0

  return (
    <main className="page">
      <Link to="/profil" className="back-link">
        ← Profil
      </Link>
      <h1>Interessen und Budget</h1>
      {error && (
        <Alert action={<Button variant="secondary" onClick={() => void retry()} loading={saving}>Erneut versuchen</Button>}>
          {error}
        </Alert>
      )}
      <section className="card form-section">
        <h2>Interessen</h2>
        <ChipGroup label="Interessen" options={INTERESTS} selected={interests} onToggle={(v) => setInterests((l) => toggle(l, v))} />
        {interests.length === 0 && <FieldError message={SELECT_ONE} />}
      </section>
      <section className="card form-section">
        <h2>Verkehrsmittel</h2>
        <ChipGroup label="Verkehrsmittel" options={MOBILITY} selected={mobility} onToggle={(v) => setMobility((l) => toggle(l, v))} />
        {mobility.length === 0 && <FieldError message={SELECT_ONE} />}
      </section>
      <section className="card form-section">
        <h2>Standard-Budget</h2>
        <BudgetSlider value={budget} onChange={setBudget} />
      </section>
      <Button onClick={() => void save({ interests, mobility, defaultBudget: budget })} disabled={!valid} loading={saving}>
        Speichern
      </Button>
    </main>
  )
}
