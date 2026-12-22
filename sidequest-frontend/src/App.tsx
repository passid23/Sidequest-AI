import { useEffect, type ReactNode } from 'react'
import { BrowserRouter, Navigate, NavLink, Outlet, Route, Routes, useNavigate } from 'react-router-dom'
import { setUnauthorizedHandler } from './api/client'
import { AuthProvider, useAuth } from './auth/AuthContext'
import { Alert, Button, Spinner } from './components/ui'
import { LoginPage, RegisterPage } from './pages/AuthPages'
import { LandingPage } from './pages/landing/LandingPage'
import { HistoryDetailPage, HistoryPage } from './pages/HistoryPages'
import { HomePage } from './pages/home/HomePage'
import { OnboardingPage, PreferencesPage } from './pages/OnboardingPages'
import { ProfilePage } from './pages/ProfilePage'

function BottomNav() {
  return (
    <nav className="bottom-nav" aria-label="Hauptnavigation">
      <NavLink to="/" end>
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M12 3l2.6 6.4L21 12l-6.4 2.6L12 21l-2.6-6.4L3 12l6.4-2.6z" />
        </svg>
        Quest
      </NavLink>
      <NavLink to="/historie">
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <path d="M4 6h16M4 12h16M4 18h10" />
        </svg>
        Historie
      </NavLink>
      <NavLink to="/profil">
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <circle cx="12" cy="8" r="4" />
          <path d="M4 21c1-4 4.5-6 8-6s7 2 8 6" />
        </svg>
        Profil
      </NavLink>
    </nav>
  )
}

/** Bereich für angemeldete Nutzerinnen mit unterer Navigationsleiste. */
function AppLayout() {
  const { me } = useAuth()
  if (!me) return <Navigate to="/" replace />
  if (!me.onboardingDone) return <Navigate to="/onboarding" replace />
  return (
    <div className="app-shell">
      <Outlet />
      <BottomNav />
    </div>
  )
}

function OnboardingRoute() {
  const { me } = useAuth()
  if (!me) return <Navigate to="/" replace />
  if (me.onboardingDone) return <Navigate to="/" replace />
  return <OnboardingPage />
}

function GuestOnly({ children }: { children: ReactNode }) {
  const { me } = useAuth()
  return me ? <Navigate to="/" replace /> : <>{children}</>
}

function AppRoutes() {
  const { me, loadError, signOut, refresh } = useAuth()
  const navigate = useNavigate()

  useEffect(() => {
    setUnauthorizedHandler(() => {
      signOut()
      navigate('/anmelden', { replace: true, state: { message: 'Bitte melde dich erneut an.' } })
    })
  }, [signOut, navigate])

  if (me === undefined) {
    return (
      <main className="page">
        {loadError ? (
          <Alert action={<Button variant="secondary" onClick={() => void refresh()}>Erneut versuchen</Button>}>{loadError}</Alert>
        ) : (
          <Spinner />
        )}
      </main>
    )
  }

  return (
    <Routes>
      <Route path="/registrieren" element={<GuestOnly><RegisterPage /></GuestOnly>} />
      <Route path="/anmelden" element={<GuestOnly><LoginPage /></GuestOnly>} />
      <Route path="/onboarding" element={<OnboardingRoute />} />
      {/* Startseite auch für Angemeldete erreichbar */}
      <Route path="/start" element={<LandingPage />} />
      {me ? (
        <Route element={<AppLayout />}>
          <Route path="/" element={<HomePage />} />
          <Route path="/historie" element={<HistoryPage />} />
          <Route path="/historie/:id" element={<HistoryDetailPage />} />
          <Route path="/profil" element={<ProfilePage />} />
          <Route path="/profil/einstellungen" element={<PreferencesPage />} />
        </Route>
      ) : (
        <Route path="/" element={<LandingPage />} />
      )}
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}

export default function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <AppRoutes />
      </BrowserRouter>
    </AuthProvider>
  )
}
