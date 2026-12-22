import { useEffect, type ButtonHTMLAttributes, type ReactNode } from 'react'
import { formatBudget, formatXp } from '../api/labels'
import { useDelayedFlag } from './hooks'

export function Logo({ size = 'md' }: { size?: 'md' | 'lg' }) {
  return (
    <div className={`logo logo-${size}`}>
      <svg viewBox="0 0 64 64" aria-hidden="true">
        <rect x="6" y="6" width="54" height="54" fill="var(--ink)" />
        <rect x="2" y="2" width="54" height="54" fill="var(--lime)" stroke="var(--ink)" strokeWidth="4" />
        <path d="M29 12l4.2 12.8L46 29l-12.8 4.2L29 46l-4.2-12.8L12 29l12.8-4.2z" fill="var(--ink)" />
      </svg>
      <span>
        Sidequest <b>AI</b>
      </span>
    </div>
  )
}

export function Spinner({ label }: { label?: string }) {
  return (
    <div className="spinner-wrap" role="status">
      <div className="spinner" />
      {label && <p>{label}</p>}
    </div>
  )
}

/** Hinweisbox oben auf der Seite. */
export function Alert({
  children,
  kind = 'error',
  action,
}: {
  children: ReactNode
  kind?: 'error' | 'info' | 'warning'
  action?: ReactNode
}) {
  return (
    <div className={`alert alert-${kind}`} role={kind === 'error' ? 'alert' : 'status'}>
      <div>{children}</div>
      {action && <div className="alert-action">{action}</div>}
    </div>
  )
}

export function FieldError({ message }: { message?: string | null }) {
  if (!message) return null
  return <p className="field-error">{message}</p>
}

/** Button, der beim Laden deaktiviert ist und nach 0,5 s eine Ladeanzeige zeigt. */
export function Button({
  loading = false,
  variant = 'primary',
  children,
  disabled,
  className = '',
  ...rest
}: ButtonHTMLAttributes<HTMLButtonElement> & { loading?: boolean; variant?: 'primary' | 'secondary' | 'ghost' | 'danger' }) {
  const showSpinner = useDelayedFlag(loading)
  return (
    <button
      type="button"
      className={`btn btn-${variant} ${className}`}
      disabled={disabled || loading}
      aria-busy={loading}
      {...rest}
    >
      {showSpinner && <span className="btn-spinner" aria-hidden="true" />}
      {children}
    </button>
  )
}

interface ChipOption<T> {
  value: T
  label: string
}

export function ChipGroup<T extends string | number>({
  options,
  selected,
  onToggle,
  label,
}: {
  options: ChipOption<T>[]
  selected: T[]
  onToggle: (value: T) => void
  label: string
}) {
  return (
    <div className="chips" role="group" aria-label={label}>
      {options.map((o) => {
        const active = selected.includes(o.value)
        return (
          <button
            key={String(o.value)}
            type="button"
            className={`chip ${active ? 'chip-active' : ''}`}
            aria-pressed={active}
            onClick={() => onToggle(o.value)}
          >
            {o.label}
          </button>
        )
      })}
    </div>
  )
}

export function BudgetSlider({ value, onChange, id }: { value: number; onChange: (v: number) => void; id?: string }) {
  return (
    <div className="slider">
      <input
        id={id}
        type="range"
        min={0}
        max={50}
        step={5}
        value={value}
        onChange={(e) => onChange(Number(e.target.value))}
        aria-valuetext={formatBudget(value)}
      />
      <span className="slider-value">{formatBudget(value)}</span>
    </div>
  )
}

export function Counter({ value, min, max, onChange }: { value: number; min: number; max: number; onChange: (v: number) => void }) {
  return (
    <div className="counter">
      <button type="button" className="counter-btn" onClick={() => onChange(value - 1)} disabled={value <= min} aria-label="Weniger">
        –
      </button>
      <span className="counter-value" aria-live="polite">
        {value}
      </span>
      <button type="button" className="counter-btn" onClick={() => onChange(value + 1)} disabled={value >= max} aria-label="Mehr">
        +
      </button>
    </div>
  )
}

/** Fenster, das sich von unten öffnet. */
export function BottomSheet({ title, onClose, children }: { title: string; onClose: () => void; children: ReactNode }) {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => e.key === 'Escape' && onClose()
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose])
  return (
    <div className="sheet-backdrop" onClick={onClose}>
      <div className="sheet" role="dialog" aria-modal="true" aria-label={title} onClick={(e) => e.stopPropagation()}>
        <div className="sheet-handle" />
        <h2>{title}</h2>
        {children}
      </div>
    </div>
  )
}

export function Stars({ value, onChange, size = 'md' }: { value: number; onChange?: (v: number) => void; size?: 'sm' | 'md' }) {
  return (
    <div className={`stars stars-${size}`} role={onChange ? 'radiogroup' : 'img'} aria-label={`${value} von 5 Sternen`}>
      {[1, 2, 3, 4, 5].map((n) =>
        onChange ? (
          <button
            key={n}
            type="button"
            role="radio"
            aria-checked={value === n}
            aria-label={`${n} Sterne`}
            className={n <= value ? 'star star-on' : 'star'}
            onClick={() => onChange(n)}
          >
            ★
          </button>
        ) : (
          <span key={n} className={n <= value ? 'star star-on' : 'star'}>
            ★
          </span>
        ),
      )}
    </div>
  )
}

export function LevelBar({ totalXp, levelStartXp, nextLevelXp, level }: { totalXp: number; levelStartXp: number; nextLevelXp: number; level: number }) {
  const percent = Math.min(100, Math.max(0, ((totalXp - levelStartXp) / (nextLevelXp - levelStartXp)) * 100))
  return (
    <div className="levelbar">
      <div className="levelbar-track">
        <div className="levelbar-fill" style={{ width: `${percent}%` }} />
      </div>
      <p className="levelbar-text">
        {formatXp(totalXp)} / {formatXp(nextLevelXp)} XP bis Level {level + 1}
      </p>
    </div>
  )
}
