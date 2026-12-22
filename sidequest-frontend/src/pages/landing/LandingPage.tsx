import { type CSSProperties, type ReactNode } from 'react'
import { Link } from 'react-router-dom'
import { useReveal, useScrolled } from '../../components/hooks'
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

/* ---------- Hero ---------- */

/** Beispiel-Quest als Karte, leicht schräg gestapelt. */
function HeroVisual() {
  return (
    <div className="hero-visual" aria-hidden="true">
      <div className="hero-stack hero-stack-back" />
      <div className="hero-stack hero-stack-mid" />
      <article className="demo-card">
        <header className="demo-card-head">
          <span className="demo-diff">●●</span>
          <p className="demo-title">Der große Kuchen-Check</p>
        </header>
        <div className="demo-card-body">
          <p className="demo-meta mono">Café · 450 m · 60 Min · 10 € p. P.</p>
          <ul className="demo-steps">
            <li className="done">
              <span className="demo-check" />
              Fensterplatz schnappen
            </li>
            <li className="done">
              <span className="demo-check" />
              Drei Kuchen bestellen
            </li>
            <li>
              <span className="demo-check" />
              Den Sieger küren
            </li>
          </ul>
        </div>
        <footer className="demo-card-foot">
          <span>🌤 18 °C, leicht bewölkt</span>
          <span className="pill pill-lime">+200 XP</span>
        </footer>
      </article>
      <span className="sticker sticker-burst">
        +200
        <br />
        XP
      </span>
      <span className="sticker sticker-tag">📍 echt. in deiner Nähe.</span>
    </div>
  )
}

function Hero() {
  const facts = [
    ['Echte Orte', 'aus OpenStreetMap', 'lime'],
    ['Live-Wetter', 'drinnen oder draußen', 'blue'],
    ['XP & Level', 'mit Wochen-Streak', 'pink'],
  ]
  return (
    <section className="hero" aria-labelledby="hero-title">
      <div className="container hero-grid">
        <div className="hero-content">
          <p className="pill pill-paper hero-check" data-reveal>
            <span className="dot" aria-hidden="true" />
            Echte Orte · Echtes Wetter · Gleich um die Ecke
          </p>
          <h1 id="hero-title" className="display" data-reveal style={delay(100)}>
            Stop scrolling.
            <br />
            <span className="mark">Start living.</span>
          </h1>
          <p className="hero-lead" data-reveal style={delay(200)}>
            Sidequest AI macht aus freier Zeit eine konkrete Mission an einem echten Ort in deiner Nähe. Passend zu
            Zeit, Budget, Wetter und Laune.
          </p>
          <div className="hero-actions" data-reveal style={delay(300)}>
            <Link to="/registrieren" className="btn btn-primary btn-lg">
              Loslegen →
            </Link>
            <a href="#ablauf" className="btn btn-secondary btn-lg">
              So funktioniert's
            </a>
          </div>
          <ul className="hero-facts" data-reveal style={delay(400)}>
            {facts.map(([title, text, tone]) => (
              <li key={title} className={`tone-${tone}`}>
                <strong>{title}</strong>
                <span>{text}</span>
              </li>
            ))}
          </ul>
        </div>
        <div data-reveal style={delay(250)}>
          <HeroVisual />
        </div>
      </div>
    </section>
  )
}

function Marquee() {
  const words = ['Echte Orte', 'Live-Wetter', 'XP sammeln', 'Level steigen', 'Offline abhaken', 'Raus da']
  const row = words.map((w) => (
    <span key={w}>
      {w} <i>✦</i>
    </span>
  ))
  return (
    <div className="marquee" aria-hidden="true">
      <div className="marquee-track">
        <div>{row}</div>
        <div>{row}</div>
      </div>
    </div>
  )
}

function SectionHeader({ no, kicker, title, lead, id }: { no: string; kicker: string; title: ReactNode; lead: string; id: string }) {
  return (
    <div className="section-head">
      <div data-reveal>
        <p className="kicker">
          <span className="kicker-no">{no}</span>
          {kicker}
        </p>
        <h2 id={id} className="h2">
          {title}
        </h2>
      </div>
      <p className="section-lead" data-reveal style={delay(120)}>
        {lead}
      </p>
    </div>
  )
}

/* ---------- Kleine UI-Ausschnitte für die Ablauf-Karten ---------- */

function MiniInputs() {
  const rows = [
    ['Zeit', '120 Min'],
    ['Budget', '10 € p. P.'],
    ['Gruppe', '3 Personen'],
    ['Stimmung', 'Gesellig'],
  ]
  return (
    <div className="mini-ui">
      <p className="mini-kicker">Deine Angaben</p>
      <dl className="mini-rows">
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

function MiniQuest() {
  return (
    <div className="mini-ui">
      <p className="mini-kicker">Neue Sidequest</p>
      <p className="mini-title">Der große Kuchen-Check</p>
      <p className="mini-meta mono">Café · 450 m · 60 Min</p>
      <span className="pill pill-lime mono">+200 XP</span>
    </div>
  )
}

function MiniSteps() {
  const steps: [string, boolean][] = [
    ['Fensterplatz schnappen', true],
    ['Drei Kuchen bestellen', true],
    ['Den Sieger küren', false],
  ]
  return (
    <div className="mini-ui">
      <p className="mini-kicker">Unterwegs · 2 von 3</p>
      <ul className="mini-steps">
        {steps.map(([text, done]) => (
          <li key={text} className={done ? 'done' : ''}>
            <span className="demo-check" aria-hidden="true" />
            {text}
          </li>
        ))}
      </ul>
    </div>
  )
}

function MiniProgress() {
  const weeks = [2, 3, 1, 3, 4, 3]
  return (
    <div className="mini-ui">
      <p className="mini-kicker">Level 3 · 4 Wochen Streak</p>
      <div className="mini-bars" aria-hidden="true">
        {weeks.map((h, i) => (
          <span key={i} style={{ height: `${h * 22}%` }} />
        ))}
      </div>
      <div className="mini-axis mono">
        <span>6 Wo.</span>
        <span>3 Wo.</span>
        <span>Heute</span>
      </div>
    </div>
  )
}

const STEPS = [
  {
    title: 'Angaben machen',
    text: 'Zeit, Budget, Gruppe und Stimmung wählen. Standort und Wetter kommen automatisch dazu.',
    visual: <MiniInputs />,
  },
  {
    title: 'Quest bekommen',
    text: 'Die KI baut aus echten Orten in deiner Nähe eine konkrete Mission. Passt nicht? Nächste.',
    visual: <MiniQuest />,
  },
  {
    title: 'Unterwegs abhaken',
    text: 'Schritt für Schritt, auch ohne Netz. Das Handy bleibt dabei meistens in der Tasche.',
    visual: <MiniSteps />,
  },
  {
    title: 'XP sammeln',
    text: 'Für jede Quest gibt es XP. Level steigen, Streak halten und sehen, was du schon erlebt hast.',
    visual: <MiniProgress />,
  },
]

function HowItWorks() {
  return (
    <section className="section" id="ablauf" aria-labelledby="ablauf-title">
      <div className="container">
        <SectionHeader
          id="ablauf-title"
          no="01"
          kicker="So funktioniert's"
          title={
            <>
              Vier Schritte vom Sofa <span className="mark">nach draußen.</span>
            </>
          }
          lead="Keine Planung, kein Gruppenchat mit 40 Nachrichten. Du sagst, was geht, Sidequest AI macht daraus eine Mission."
        />
        <ol className="steps-grid">
          {STEPS.map((step, i) => (
            <li key={step.title} className={`step-card step-${i + 1}`} data-reveal style={delay(i * 100)}>
              <div className="step-visual">
                <span className="step-no mono">0{i + 1}</span>
                {step.visual}
              </div>
              <div className="step-body">
                <h3>{step.title}</h3>
                <p>{step.text}</p>
              </div>
            </li>
          ))}
        </ol>
      </div>
    </section>
  )
}

/* ---------- Was dich erwartet ---------- */

const FEATURES = [
  {
    icon: '📍',
    title: 'Echte Orte',
    text: 'Cafés, Parks, Museen und mehr aus OpenStreetMap. Geschlossene Orte werden laut Öffnungszeiten aussortiert.',
  },
  {
    icon: '🌦',
    title: 'Live-Wetter',
    text: 'Regnet es, schlägt Sidequest eher etwas drinnen vor. Sonnenuntergang und Temperatur fließen mit ein.',
  },
  {
    icon: '🧭',
    title: 'Passender Radius',
    text: 'Zu Fuß, mit dem Rad, den Öffis oder dem Auto: Der Suchradius richtet sich danach, wie du unterwegs bist.',
  },
  {
    icon: '💶',
    title: 'Dein Budget',
    text: 'Von gratis bis 50 € pro Person. Die Quest bleibt in dem Rahmen, den du vorgibst.',
  },
  {
    icon: '👯',
    title: 'Solo oder Gruppe',
    text: 'Bis zu zehn Leute, eine Mission. Ab zwei Personen gibt es Bonus-XP.',
  },
  {
    icon: '📴',
    title: 'Auch offline',
    text: 'Abgehakte Schritte werden gespeichert und synchronisiert, sobald du wieder Netz hast.',
  },
]

function Features() {
  return (
    <section className="section section-tint" id="erwartet" aria-labelledby="erwartet-title">
      <div className="container">
        <SectionHeader
          id="erwartet-title"
          no="02"
          kicker="Was dich erwartet"
          title={
            <>
              Keine Ideen-Listen. <span className="mark mark-pink">Echte Missionen.</span>
            </>
          }
          lead="Jede Quest hat einen echten Ort, eine Dauer, Kosten und klare Schritte. Das Backend prüft jede Antwort der KI, bevor du sie siehst."
        />
        <ul className="feature-grid">
          {FEATURES.map((f, i) => (
            <li key={f.title} className="feature-card" data-reveal style={delay((i % 3) * 100)}>
              <span className="feature-icon" aria-hidden="true">
                {f.icon}
              </span>
              <h3>{f.title}</h3>
              <p>{f.text}</p>
            </li>
          ))}
        </ul>
      </div>
    </section>
  )
}

/* ---------- Fortschritt ---------- */

function Progress() {
  const xp = [
    ['●', 'Leicht', '150 XP'],
    ['●●', 'Mittel', '300 XP'],
    ['●●●', 'Schwer', '450 XP'],
    ['👯', 'Ab 2 Personen', '+50 XP'],
  ]
  return (
    <section className="section" id="fortschritt" aria-labelledby="fortschritt-title">
      <div className="container progress-grid">
        <div>
          <SectionHeader
            id="fortschritt-title"
            no="03"
            kicker="Fortschritt"
            title={
              <>
                Jede Quest zählt. <span className="mark mark-blue">Wirklich.</span>
              </>
            }
            lead="XP gibt es fürs Abschließen, berechnet vom Backend. Schwierigere Quests bringen mehr. Wer jede Woche rausgeht, baut seinen Streak auf."
          />
          <table className="xp-table" data-reveal>
            <caption className="sr-only">XP pro Quest</caption>
            <tbody>
              {xp.map(([icon, label, value]) => (
                <tr key={label}>
                  <td className="mono">{icon}</td>
                  <th scope="row">{label}</th>
                  <td className="mono">{value}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <div className="profile-demo" data-reveal style={delay(150)} aria-hidden="true">
          <div className="profile-demo-head">
            <span className="avatar">M</span>
            <div>
              <p className="profile-demo-name">mia_draussen</p>
              <span className="pill pill-lime mono">Level 4</span>
            </div>
          </div>
          <div className="levelbar-track">
            <div className="levelbar-fill" style={{ width: '64%' }} />
          </div>
          <p className="levelbar-text">1.920 / 2.400 XP bis Level 5</p>
          <div className="profile-demo-stats">
            <div>
              <strong>14</strong>
              <span>Quests</span>
            </div>
            <div>
              <strong>🔥 5</strong>
              <span>Wochen</span>
            </div>
            <div>
              <strong>3</strong>
              <span>Diese Woche</span>
            </div>
          </div>
        </div>
      </div>
    </section>
  )
}

/* ---------- FAQ ---------- */

const FAQ = [
  {
    q: 'Woher kommen die Orte?',
    a: 'Aus OpenStreetMap. Sidequest sucht passende Orte rund um deinen Standort und gibt nur diese an die KI weiter. So landest du nie an einem erfundenen Ort.',
  },
  {
    q: 'Was, wenn mir eine Quest nicht gefällt?',
    a: 'Tippe auf „Andere Quest“ und sag optional, warum. Wenn ein Ort geschlossen war, wird er für 30 Tage nicht mehr vorgeschlagen.',
  },
  {
    q: 'Brauche ich unterwegs Internet?',
    a: 'Nein. Schritte kannst du auch ohne Netz abhaken, sie werden gespeichert und übertragen, sobald du wieder online bist.',
  },
  {
    q: 'Wie lange dauert es, bis eine Quest da ist?',
    a: 'Die Quest-Texte schreibt ein lokales Sprachmodell. Je nach Rechner dauert das bis zu einer Minute. Dafür bekommst du eine Mission, die wirklich passt.',
  },
  {
    q: 'Bekomme ich XP, wenn ich abbreche?',
    a: 'Nein, XP gibt es nur fürs Abschließen. Die Quest bleibt aber in deiner Historie.',
  },
]

function Faq() {
  return (
    <section className="section section-tint" id="faq" aria-labelledby="faq-title">
      <div className="container faq-wrap">
        <div className="faq-head" data-reveal>
          <p className="kicker">
            <span className="kicker-no">04</span>
            FAQ
          </p>
          <h2 id="faq-title" className="h2">
            Fragen? <span className="mark mark-orange">Antworten.</span>
          </h2>
        </div>
        <div className="faq-list">
          {FAQ.map((item, i) => (
            <details key={item.q} className="faq-item" data-reveal style={delay(i * 60)}>
              <summary>{item.q}</summary>
              <p>{item.a}</p>
            </details>
          ))}
        </div>
      </div>
    </section>
  )
}

function Cta() {
  return (
    <section className="cta" aria-labelledby="cta-title">
      <div className="container">
        <div className="cta-card" data-reveal>
          <h2 id="cta-title" className="h2">
            Dein freier Nachmittag wartet.
          </h2>
          <p>Konto anlegen, drei Fragen beantworten, erste Quest starten.</p>
          <div className="hero-actions">
            <Link to="/registrieren" className="btn btn-dark btn-lg">
              Jetzt loslegen →
            </Link>
            <Link to="/anmelden" className="btn btn-secondary btn-lg">
              Ich hab schon ein Konto
            </Link>
          </div>
        </div>
      </div>
    </section>
  )
}

function Footer() {
  return (
    <footer className="site-footer">
      <div className="container site-footer-inner">
        <Logo />
        <p className="mono">Stop scrolling. Start living.</p>
      </div>
    </footer>
  )
}

export function LandingPage() {
  useReveal()
  return (
    <div className="landing">
      <SiteNav />
      <main>
        <Hero />
        <Marquee />
        <HowItWorks />
        <Features />
        <Progress />
        <Faq />
        <Cta />
      </main>
      <Footer />
    </div>
  )
}
