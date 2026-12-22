import { useCallback, useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api, toApiError } from '../api/client'
import { formatXp } from '../api/labels'
import type { Profile } from '../api/types'
import { useAuth } from '../auth/AuthContext'
import { Alert, Button, LevelBar, Spinner } from '../components/ui'

export function ProfilePage() {
  const { signOut } = useAuth()
  const navigate = useNavigate()
  const [profile, setProfile] = useState<Profile | null>(null)
  const [error, setError] = useState(false)
  const [loading, setLoading] = useState(true)

  const load = useCallback(async () => {
    setLoading(true)
    setError(false)
    try {
      setProfile(await api.profile())
    } catch (e) {
      if (toApiError(e).status !== 401) setError(true)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect -- Profil beim Öffnen laden
    void load()
  }, [load])

  const logout = () => {
    signOut()
    navigate('/', { replace: true })
  }

  return (
    <main className="page">
      {error && (
        <Alert action={<Button variant="secondary" onClick={() => void load()} loading={loading}>Erneut versuchen</Button>}>
          Profil konnte nicht geladen werden.
        </Alert>
      )}
      {loading && !profile && <Spinner />}
      {profile && (
        <>
          <header className="profile-head">
            <div className="avatar" aria-hidden="true">
              {profile.displayName.charAt(0).toUpperCase()}
            </div>
            <div>
              <h1>{profile.displayName}</h1>
              <p className="level-text">Level {profile.level}</p>
            </div>
          </header>
          <section className="card">
            <LevelBar totalXp={profile.totalXp} levelStartXp={profile.levelStartXp} nextLevelXp={profile.nextLevelXp} level={profile.level} />
          </section>
          <section className="stats">
            <div className="stat">
              <span className="stat-value">{profile.questsTotal}</span>
              <span className="stat-label">Quests gesamt</span>
            </div>
            <div className="stat">
              <span className="stat-value">{profile.questsThisWeek}</span>
              <span className="stat-label">Diese Woche</span>
            </div>
            <div className="stat">
              <span className="stat-value">🔥 {profile.weekStreak}</span>
              <span className="stat-label">Wochen-Streak</span>
            </div>
            <div className="stat">
              <span className="stat-value stat-text">{profile.favoriteCategory ?? '–'}</span>
              <span className="stat-label">Lieblingskategorie</span>
            </div>
          </section>
          {profile.questsTotal === 0 && <p className="muted center">Schließe deine erste Quest ab, um Level 2 zu erreichen!</p>}
          <p className="muted center small">{formatXp(profile.totalXp)} XP gesamt</p>
        </>
      )}
      <div className="profile-actions">
        <Link to="/profil/einstellungen" className="btn btn-secondary">
          Interessen und Budget ändern
        </Link>
        <Button variant="ghost" onClick={logout}>
          Abmelden
        </Button>
      </div>
    </main>
  )
}
