import { useEffect, useRef, useState, type FormEvent } from 'react'
import { api, toApiError } from '../../api/client'
import { MOODS, SETTINGS, TIMES } from '../../api/labels'
import type { Mood, Setting, Weather } from '../../api/types'
import { BudgetSlider, Button, ChipGroup, Counter, FieldError } from '../../components/ui'

export interface Location {
  lat: number
  lon: number
  label: string
}

export interface FormValues {
  timeMinutes: number
  budgetPerPerson: number
  groupSize: number
  mood: Mood | null
  setting: Setting
}

interface Props {
  values: FormValues
  onChange: (update: (values: FormValues) => FormValues) => void
  location: Location | null
  onLocation: (location: Location | null) => void
  onSubmit: () => void
}

type WeatherState = { status: 'idle' | 'loading' | 'error' } | { status: 'ok'; weather: Weather }

export function QuestForm({ values, onChange, location, onLocation, onSubmit }: Props) {
  const [query, setQuery] = useState('')
  const [locating, setLocating] = useState(false)
  const [geocoding, setGeocoding] = useState(false)
  const [locationError, setLocationError] = useState<string | null>(null)
  const [locationHint, setLocationHint] = useState<string | null>(null)
  const [weather, setWeather] = useState<WeatherState>({ status: 'idle' })
  const inputRef = useRef<HTMLInputElement>(null)
  const askedRef = useRef(false)

  const set = <K extends keyof FormValues>(key: K, value: FormValues[K]) => onChange((v) => ({ ...v, [key]: value }))

  const requestBrowserLocation = () => {
    if (!('geolocation' in navigator)) {
      setLocationHint('Dein Browser unterstützt keine Standortabfrage. Gib bitte einen Ort ein.')
      inputRef.current?.focus()
      return
    }
    setLocating(true)
    setLocationError(null)
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setLocating(false)
        setLocationHint(null)
        setQuery('')
        onLocation({ lat: pos.coords.latitude, lon: pos.coords.longitude, label: 'Aktueller Standort' })
      },
      () => {
        setLocating(false)
        setLocationHint('Ohne Standort kann keine Quest in deiner Nähe gefunden werden. Gib bitte einen Ort ein.')
        inputRef.current?.focus()
      },
      { enableHighAccuracy: false, timeout: 10_000, maximumAge: 5 * 60_000 },
    )
  }

  // Beim Öffnen einmal nach dem Standort fragen
  useEffect(() => {
    if (askedRef.current || location) return
    askedRef.current = true
    requestBrowserLocation()
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  // Wetter laden, sobald der Standort bekannt ist
  useEffect(() => {
    if (!location) return
    let cancelled = false
    // eslint-disable-next-line react-hooks/set-state-in-effect -- Ladezustand vor der Anfrage
    setWeather({ status: 'loading' })
    api
      .weather(location.lat, location.lon)
      .then((w) => !cancelled && setWeather({ status: 'ok', weather: w }))
      .catch(() => !cancelled && setWeather({ status: 'error' }))
    return () => {
      cancelled = true
    }
  }, [location])

  const searchPlace = async () => {
    const q = query.trim()
    if (!q || geocoding) return
    setGeocoding(true)
    setLocationError(null)
    try {
      const result = await api.geocode(q)
      setLocationHint(null)
      onLocation({ lat: result.lat, lon: result.lon, label: result.label })
    } catch (e) {
      const err = toApiError(e)
      setLocationError(err.status === 404 || err.status === 400 ? 'Ort nicht gefunden. Bitte überprüfe die Eingabe.' : err.message)
    } finally {
      setGeocoding(false)
    }
  }

  const submit = (e: FormEvent) => {
    e.preventDefault()
    if (location && values.mood) onSubmit()
  }

  return (
    <form className="quest-form" onSubmit={submit} noValidate>
      <div className="field">
        <label htmlFor="location">Standort</label>
        <Button variant="secondary" className="btn-location" onClick={requestBrowserLocation} loading={locating}>
          📍 Aktuellen Standort verwenden
        </Button>
        <div className="input-row">
          <input
            id="location"
            ref={inputRef}
            placeholder="Ort, Straße oder PLZ"
            value={query}
            onChange={(e) => {
              setQuery(e.target.value)
              setLocationError(null)
            }}
            onKeyDown={(e) => {
              if (e.key === 'Enter') {
                e.preventDefault()
                void searchPlace()
              }
            }}
            aria-invalid={!!locationError}
          />
          <Button variant="secondary" onClick={() => void searchPlace()} loading={geocoding} disabled={!query.trim()}>
            Suchen
          </Button>
        </div>
        <FieldError message={locationError} />
        {locationHint && !location && <p className="hint">{locationHint}</p>}
        {location && (
          <p className="location-ok">
            ✓ {location.label}
            <span className="weather">
              {weather.status === 'loading' && ' · Wetter wird geladen …'}
              {weather.status === 'ok' && ` · Aktuell: ${weather.weather.text}`}
              {weather.status === 'error' && ' · Wetter gerade nicht verfügbar'}
            </span>
          </p>
        )}
      </div>

      <div className="field">
        <span className="label">Zeit</span>
        <ChipGroup label="Zeit" options={TIMES} selected={[values.timeMinutes]} onToggle={(v) => set('timeMinutes', v)} />
      </div>

      <div className="field">
        <label htmlFor="budget">Budget pro Person</label>
        <BudgetSlider id="budget" value={values.budgetPerPerson} onChange={(v) => set('budgetPerPerson', v)} />
      </div>

      <div className="field field-inline">
        <span className="label">Gruppengröße</span>
        <Counter value={values.groupSize} min={1} max={10} onChange={(v) => set('groupSize', v)} />
      </div>

      <div className="field">
        <span className="label">Stimmung</span>
        <ChipGroup label="Stimmung" options={MOODS} selected={values.mood ? [values.mood] : []} onToggle={(v) => set('mood', v)} />
      </div>

      <div className="field">
        <span className="label">Drinnen oder draußen</span>
        <ChipGroup label="Drinnen oder draußen" options={SETTINGS} selected={[values.setting]} onToggle={(v) => set('setting', v)} />
      </div>

      <Button type="submit" className="btn-big" disabled={!location || !values.mood}>
        Sidequest finden
      </Button>
      {!values.mood && <FieldError message="Wähle noch deine Stimmung." />}
      {values.mood && !location && <FieldError message="Gib noch deinen Standort an." />}
    </form>
  )
}
