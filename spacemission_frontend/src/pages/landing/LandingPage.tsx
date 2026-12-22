import { useRef, type CSSProperties, type ReactNode } from 'react'
import { Link } from 'react-router-dom'
import { useParallax, useReveal, useScrolled } from '../../components/hooks'
import { Logo } from '../../components/ui'
import './landing.css'

/** Verzögerung für gestaffeltes Erscheinen. */
const delay = (ms: number) => ({ '--d': `${ms}ms` }) as CSSProperties

const NAV_LINKS = [
  { href: '#ablauf', label: "So funktioniert's" },
  { href: '#erwartet', label: 'Was dich erwartet' },
  { href: '#fortschritt', label: 'Fortschritt' },
  { href: '#faq', label: 'FAQ' },
]

function SiteNav() {
  const scrolled = useScrolled(40)
  return (
    <header className={`site-nav ${scrolled ? 'is-pill' : ''}`}>
      <div className="site-nav-inner">
        <Link to="/" className="site-nav-logo" aria-label="Sidequest AI – Startseite">
          <Logo />
        </Link>
        <nav className="site-nav-links" aria-label="Seitennavigation">
          {NAV_LINKS.map((l) => (
            <a key={l.href} href={l.href}>
              {l.label}
            </a>
          ))}
        </nav>
        <div className="site-nav-actions">
          <Link to="/anmelden" className="site-nav-login">
            Anmelden
          </Link>
          <Link to="/registrieren" className="btn btn-primary btn-sm">
            Loslegen
          </Link>
        </div>
      </div>
    </header>
  )
}

/**
 * Abendszene: Wanderer auf einem Hügelkamm vor großer, warmer Sonne.
 * TODO: Bild ersetzen – echtes Foto/Loop-Video (Person im Profil, Gegenlicht, warm gegradet), WebP/AVIF + Poster.
 */
function HeroScene() {
  return (
    <svg className="hero-scene-svg" viewBox="0 0 1440 900" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
      <defs>
        <linearGradient id="sky" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#0b0b0a" />
          <stop offset="0.55" stopColor="#1a130b" />
          <stop offset="0.8" stopColor="#2a1c0e" />
        </linearGradient>
        <radialGradient id="glow" cx="900" cy="600" r="620" gradientUnits="userSpaceOnUse">
          <stop offset="0" stopColor="#fff1d6" stopOpacity="1" />
          <stop offset="0.14" stopColor="#f2c584" stopOpacity="0.95" />
          <stop offset="0.32" stopColor="#e2a35a" stopOpacity="0.55" />
          <stop offset="0.6" stopColor="#a8692e" stopOpacity="0.18" />
          <stop offset="1" stopColor="#0b0b0a" stopOpacity="0" />
        </radialGradient>
        <filter id="soft" x="-50%" y="-50%" width="200%" height="200%">
          <feGaussianBlur stdDeviation="14" />
        </filter>
      </defs>
      <rect width="1440" height="900" fill="url(#sky)" />
      <circle cx="900" cy="600" r="620" fill="url(#glow)" />
      <circle cx="900" cy="630" r="135" fill="#ffe2b0" filter="url(#soft)" />
      {/* Hügel, von hinten nach vorne */}
      <path d="M0 640 C 220 590 420 610 640 585 S 1100 600 1440 560 V900 H0Z" fill="#1c140c" opacity="0.9" />
      <path d="M0 700 C 260 655 520 690 760 660 S 1180 650 1440 680 V900 H0Z" fill="#110d08" />
      <path d="M0 770 C 300 715 600 735 880 708 S 1290 700 1440 730 V900 H0Z" fill="#070605" />
      {/* Weg mit warmem Streiflicht */}
      <path d="M560 900 C 700 820 800 760 872 712" fill="none" stroke="#e2b36f" strokeOpacity="0.22" strokeWidth="3" />
      {/* Wanderer im Profil, mit Rucksack */}
      <g fill="#050504" transform="translate(872 708)">
        <circle cx="0" cy="-104" r="11" />
        <path d="M-9 -92 h17 l5 44 h-26z" />
        <path d="M-20 -88 h12 v34 h-14z" />
        <path d="M-4 -50 l-13 50 h8 l12 -40 l10 40 h8 l-11 -50z" />
        <path d="M8 -86 l14 26 l-4 3 l-15 -22z" />
      </g>
    </svg>
  )
}

function HeroFacts() {
  const facts = [
    ['Echte Orte', 'aus OpenStreetMap'],
    ['Live-Wetter', 'drinnen oder draußen'],
    ['XP & Level', 'mit Wochen-Streak'],
  ]
  return (
    <ul className="hero-facts" data-reveal style={delay(450)}>
      {facts.map(([title, text]) => (
        <li key={title}>
          <strong>{title}</strong>
          <span>{text}</span>
        </li>
      ))}
    </ul>
  )
}

function Hero() {
  const sceneRef = useRef<HTMLDivElement>(null)
  useParallax(sceneRef, 0.12)
  return (
    <section className="hero" aria-labelledby="hero-title">
      <div className="hero-card">
        <div className="hero-scene" ref={sceneRef}>
          <HeroScene />
        </div>
        <div className="hero-shade" aria-hidden="true" />
        <div className="hero-content">
          <p className="hero-check" data-reveal>
            <svg viewBox="0 0 16 16" aria-hidden="true">
              <path d="M3 8.5l3 3 7-7" />
            </svg>
            Echte Orte · Echtes Wetter · Gleich um die Ecke
          </p>
          <h1 id="hero-title" className="display" data-reveal style={delay(120)}>
            Stop scrolling.
            <br />
            Start living.
          </h1>
          <p className="hero-lead" data-reveal style={delay(240)}>
            Sidequest AI macht aus freier Zeit eine konkrete Mission an einem echten Ort in deiner Nähe. Passend zu
            Zeit, Budget, Wetter und Laune.
          </p>
          <div className="hero-actions" data-reveal style={delay(340)}>
            <Link to="/registrieren" className="btn btn-primary">
              Loslegen
            </Link>
            <a href="#ablauf" className="btn btn-glass">
              So funktioniert's
            </a>
          </div>
          <HeroFacts />
        </div>
      </div>
    </section>
  )
}

function SectionHeader({ kicker, title, lead, id }: { kicker: string; title: ReactNode; lead: string; id: string }) {
  return (
    <div className="section-head">
      <div data-reveal>
        <p className="kicker">{kicker}</p>
        <h2 id={id} className="h2">
          {title}
        </h2>
      </div>
      <p className="section-lead" data-reveal style={delay(150)}>
        {lead}
      </p>
    </div>
  )
}

/* ---------- Kleine Glas-Overlays für die Ablauf-Karten ---------- */

function OverlayInputs() {
  const rows = [
    ['Zeit', '120 Min'],
    ['Budget', '10 € p. P.'],
    ['Gruppe', '3 Personen'],
    ['Stimmung', 'Gesellig'],
  ]
  return (
    <div className="glass-ui">
      <p className="glass-kicker">Deine Angaben</p>
      <dl className="glass-rows">
        {rows.map(([k, v]) => (
          <div key={k}>
            <dt>{k}</dt>
            <dd className="mono">{v}</dd>
          </div>
        ))}
      </dl>
    </div>
  )
}

function OverlayQuest() {
  return (
    <div className="glass-ui">
      <p className="glass-kicker">Neue Sidequest</p>
      <p className="glass-title">Der große Kuchen-Check</p>
      <p className="glass-meta mono">Café · 450 m · 60 Min</p>
      <span className="glass-badge mono">+200 XP</span>
    </div>
  )
}

function OverlaySteps() {
  const steps: [string, boolean][] = [
    ['Fensterplatz schnappen', true],
    ['Drei Kuchen bestellen', true],
    ['Den Sieger küren', false],
  ]
  return (
    <div className="glass-ui">
      <p className="glass-kicker">Unterwegs · 2 von 3</p>
      <ul className="glass-steps">
        {steps.map(([text, done]) => (
          <li key={text} className={done ? 'done' : ''}>
            <span className="glass-check" aria-hidden="true" />
            {text}
          </li>
        ))}
      </ul>
    </div>
  )
}

function OverlayProgress() {
  const weeks = [2, 3, 1, 3, 4, 3]
  return (
    <div className="glass-ui">
      <p className="glass-kicker">Level 3 · 4 Wochen Streak</p>
      <div className="glass-bars" aria-hidden="true">
        {weeks.map((h, i) => (
          <span key={i} style={{ height: `${h * 22}%` }} />
        ))}
      </div>
      <div className="glass-axis mono">
        <span>Heute</span>
        <span>3 Wo.</span>
        <span>6 Wo.</span>
      </div>
    </div>
  )
}

const STEPS = [
  {
    title: 'Angaben machen',
    text: 'Zeit, Budget, Gruppe und Stimmung wählen. Standort und Wetter kommen automatisch dazu.',
    overlay: <OverlayInputs />,
  },
  {
    title: 'Quest bekommen',
    text: 'Die KI baut aus echten Orten in deiner Nähe eine konkrete Mission. Passt nicht? Nächste.',
    overlay: <OverlayQuest />,
  },
  {
    title: 'Unterwegs abhaken',
    text: 'Schritt für Schritt, auch ohne Netz. Das Handy bleibt dabei meistens in der Tasche.',
    overlay: <OverlaySteps />,
  },
  {
    title: 'XP sammeln',
    text: 'Für jede Quest gibt es XP. Level steigen, Streak halten und sehen, was du schon erlebt hast.',
    overlay: <OverlayProgress />,
  },
]

function HowItWorks() {
  return (
    <section className="section section-light" id="ablauf" aria-labelledby="ablauf-title">
      <div className="container">
        <SectionHeader
          id="ablauf-title"
          kicker="01 · So funktioniert's"
          title={
            <>
              Vier Schritte vom Sofa
              <br />
              nach draußen.
            </>
          }
          lead="Keine Planung, kein Gruppenchat mit 40 Nachrichten. Du sagst, was geht, Sidequest AI macht daraus eine Mission."
        />
        <ol className="steps-grid">
          {STEPS.map((step, i) => (
            <li key={step.title} className="step-card" data-reveal style={delay(i * 120)}>
              {/* TODO: Bild ersetzen – Foto passend zum Schritt (warm, Gegenlicht, keine Gesichter frontal) */}
              <div className={`step-visual scene-${i + 1}`}>
                <span className="step-no mono">0{i + 1}</span>
                {step.overlay}
              </div>
              <h3>{step.title}</h3>
              <p>{step.text}</p>
            </li>
          ))}
        </ol>
      </div>
    </section>
  )
}

export function LandingPage() {
  useReveal()
  return (
    <div className="landing">
      <SiteNav />
      <main>
        <Hero />
        <HowItWorks />
      </main>
    </div>
  )
}
