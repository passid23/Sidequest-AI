import { useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { api, toApiError } from '../api/client'
import { useAuth } from '../auth/AuthContext'
import { Alert, Button, FieldError, Logo } from '../components/ui'

function PasswordInput({
  id,
  value,
  onChange,
  onBlur,
  autoComplete,
  invalid,
}: {
  id: string
  value: string
  onChange: (v: string) => void
  onBlur?: () => void
  autoComplete: string
  invalid?: boolean
}) {
  const [visible, setVisible] = useState(false)
  return (
    <div className="password">
      <input
        id={id}
        type={visible ? 'text' : 'password'}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        onBlur={onBlur}
        autoComplete={autoComplete}
        aria-invalid={invalid}
      />
      <button
        type="button"
        className="password-toggle"
        onClick={() => setVisible((v) => !v)}
        aria-label={visible ? 'Passwort verbergen' : 'Passwort anzeigen'}
      >
        {visible ? (
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M3 3l18 18M10.6 10.6a2 2 0 002.8 2.8M9.9 5.1A9.8 9.8 0 0112 5c5 0 9 4.5 10 7-.4 1-1.3 2.4-2.6 3.7M6.6 6.6C4.4 8 2.8 10.2 2 12c1 2.5 5 7 10 7 1.6 0 3.1-.4 4.4-1.1" />
          </svg>
        ) : (
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M2 12c1-2.5 5-7 10-7s9 4.5 10 7c-1 2.5-5 7-10 7S3 14.5 2 12z" />
            <circle cx="12" cy="12" r="3" />
          </svg>
        )}
      </button>
    </div>
  )
}

const NAME_RE = /^[A-Za-z0-9_]{3,20}$/
const EMAIL_RE = /^[^@\s]+@[^@\s]+\.[^@\s]+$/
const PASSWORD_RE = /^(?=.*\d).{8,}$/

type RegisterField = 'displayName' | 'email' | 'password' | 'repeat'

export function RegisterPage() {
  const { signIn } = useAuth()
  const navigate = useNavigate()
  const [values, setValues] = useState({ displayName: '', email: '', password: '', repeat: '' })
  const [touched, setTouched] = useState<Partial<Record<RegisterField, boolean>>>({})
  const [serverErrors, setServerErrors] = useState<Record<string, string>>({})
  const [generalError, setGeneralError] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)

  const clientErrors: Partial<Record<RegisterField, string>> = {
    displayName: NAME_RE.test(values.displayName.trim()) ? undefined : '3 bis 20 Zeichen, nur Buchstaben, Zahlen und _.',
    email: EMAIL_RE.test(values.email.trim()) ? undefined : 'Bitte gib eine gültige E-Mail-Adresse ein.',
    password: PASSWORD_RE.test(values.password) ? undefined : 'Mindestens 8 Zeichen, davon mindestens eine Zahl.',
    repeat: values.repeat === values.password && values.repeat ? undefined : 'Die Passwörter stimmen nicht überein.',
  }
  const valid = Object.values(clientErrors).every((e) => !e)

  const errorFor = (field: RegisterField) => (touched[field] ? clientErrors[field] : undefined) ?? serverErrors[field]

  const update = (field: RegisterField, value: string) => {
    setValues((v) => ({ ...v, [field]: value }))
    setServerErrors((e) => ({ ...e, [field]: '' }))
  }

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    if (!valid || loading) return
    setLoading(true)
    setGeneralError(null)
    try {
      const auth = await api.register(values.displayName.trim(), values.email.trim(), values.password)
      await signIn(auth)
      navigate('/onboarding', { replace: true })
    } catch (err) {
      const error = toApiError(err)
      if (Object.keys(error.fieldErrors).length > 0) setServerErrors(error.fieldErrors)
      else setGeneralError(error.message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <main className="auth-page">
      <Logo />
      <h1>Konto erstellen</h1>
      {generalError && <Alert>{generalError}</Alert>}
      <form onSubmit={submit} noValidate className="form">
        <div className="field">
          <label htmlFor="displayName">Anzeigename</label>
          <input
            id="displayName"
            value={values.displayName}
            onChange={(e) => update('displayName', e.target.value)}
            onBlur={() => setTouched((t) => ({ ...t, displayName: true }))}
            autoComplete="username"
            aria-invalid={!!errorFor('displayName')}
            maxLength={20}
          />
          <FieldError message={errorFor('displayName')} />
        </div>
        <div className="field">
          <label htmlFor="email">E-Mail</label>
          <input
            id="email"
            type="email"
            value={values.email}
            onChange={(e) => update('email', e.target.value)}
            onBlur={() => setTouched((t) => ({ ...t, email: true }))}
            autoComplete="email"
            aria-invalid={!!errorFor('email')}
          />
          <FieldError message={errorFor('email')} />
        </div>
        <div className="field">
          <label htmlFor="password">Passwort</label>
          <PasswordInput
            id="password"
            value={values.password}
            onChange={(v) => update('password', v)}
            onBlur={() => setTouched((t) => ({ ...t, password: true }))}
            autoComplete="new-password"
            invalid={!!errorFor('password')}
          />
          <FieldError message={errorFor('password')} />
        </div>
        <div className="field">
          <label htmlFor="repeat">Passwort wiederholen</label>
          <PasswordInput
            id="repeat"
            value={values.repeat}
            onChange={(v) => update('repeat', v)}
            onBlur={() => setTouched((t) => ({ ...t, repeat: true }))}
            autoComplete="new-password"
            invalid={!!errorFor('repeat')}
          />
          <FieldError message={errorFor('repeat')} />
        </div>
        <Button type="submit" disabled={!valid} loading={loading}>
          Registrieren
        </Button>
      </form>
      <p className="auth-switch">
        Schon ein Konto? <Link to="/anmelden">Anmelden</Link>
      </p>
    </main>
  )
}

export function LoginPage() {
  const { signIn } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const hint = (location.state as { message?: string } | null)?.message
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)

  const valid = email.trim() !== '' && password !== ''

  const submit = async (e: FormEvent) => {
    e.preventDefault()
    if (!valid || loading) return
    setLoading(true)
    setError(null)
    try {
      await signIn(await api.login(email.trim(), password))
      navigate('/', { replace: true })
    } catch (err) {
      setError(toApiError(err).message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <main className="auth-page">
      <Logo />
      <h1>Anmelden</h1>
      {hint && !error && <Alert kind="info">{hint}</Alert>}
      {error && <Alert>{error}</Alert>}
      <form onSubmit={submit} noValidate className="form">
        <div className="field">
          <label htmlFor="email">E-Mail</label>
          <input id="email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} autoComplete="email" />
        </div>
        <div className="field">
          <label htmlFor="password">Passwort</label>
          <PasswordInput id="password" value={password} onChange={setPassword} autoComplete="current-password" />
        </div>
        <Button type="submit" disabled={!valid} loading={loading}>
          Anmelden
        </Button>
      </form>
      <p className="auth-switch">
        Noch kein Konto? <Link to="/registrieren">Registrieren</Link>
      </p>
    </main>
  )
}
