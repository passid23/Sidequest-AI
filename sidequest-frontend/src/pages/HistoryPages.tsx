import { useCallback, useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api, toApiError } from '../api/client'
import { RATING_TAGS, formatDate, formatDuration, formatXp } from '../api/labels'
import type { HistoryItem, Quest } from '../api/types'
import { Alert, Button, Spinner, Stars } from '../components/ui'
import { QuestCard } from './home/QuestViews'

type Filter = 'ALLE' | 'ABGESCHLOSSEN' | 'ABGEBROCHEN'

const FILTERS: { value: Filter; label: string }[] = [
  { value: 'ALLE', label: 'Alle' },
  { value: 'ABGESCHLOSSEN', label: 'Abgeschlossen' },
  { value: 'ABGEBROCHEN', label: 'Abgebrochen' },
]

function StatusBadge({ status }: { status: HistoryItem['status'] | Quest['status'] }) {
  return (
    <span className={`badge badge-${status.toLowerCase()}`}>{status === 'ABGESCHLOSSEN' ? 'Abgeschlossen' : 'Abgebrochen'}</span>
  )
}

export function HistoryPage() {
  const [filter, setFilter] = useState<Filter>('ALLE')
  const [items, setItems] = useState<HistoryItem[]>([])
  const [page, setPage] = useState(0)
  const [hasMore, setHasMore] = useState(false)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const load = useCallback(async (f: Filter, p: number) => {
    setLoading(true)
    setError(null)
    try {
      const res = await api.history(f, p)
      setItems((prev) => (p === 0 ? res.items : [...prev, ...res.items]))
      setHasMore(res.hasMore)
      setPage(p)
    } catch (e) {
      setError(toApiError(e).message)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect -- Daten beim Filterwechsel laden
    void load(filter, 0)
  }, [filter, load])

  const empty = !loading && !error && items.length === 0

  return (
    <main className="page">
      <h1>Deine Sidequests</h1>
      <div className="chips filter-chips" role="tablist">
        {FILTERS.map((f) => (
          <button
            key={f.value}
            type="button"
            role="tab"
            aria-selected={filter === f.value}
            className={`chip ${filter === f.value ? 'chip-active' : ''}`}
            onClick={() => setFilter(f.value)}
          >
            {f.label}
          </button>
        ))}
      </div>

      {error && (
        <Alert action={<Button variant="secondary" onClick={() => void load(filter, page)}>Erneut versuchen</Button>}>{error}</Alert>
      )}

      {empty && filter === 'ALLE' && (
        <div className="empty card">
          <p>Noch keine Quests. Zeit für deine erste Sidequest!</p>
          <Link to="/" className="btn btn-primary">
            Quest finden
          </Link>
        </div>
      )}
      {empty && filter !== 'ALLE' && <p className="empty muted">Keine Quests mit diesem Filter.</p>}

      <ul className="history-list">
        {items.map((item) => (
          <li key={item.id}>
            <Link to={`/historie/${item.id}`} className="history-item">
              <div className="history-main">
                <span className="history-date">{formatDate(item.date)}</span>
                <b className="history-title">{item.title}</b>
                <span className="history-place">📍 {item.placeName}</span>
              </div>
              <div className="history-side">
                <StatusBadge status={item.status} />
                <span className={item.xpEarned > 0 ? 'xp-plus' : 'xp-zero'}>
                  {item.xpEarned > 0 ? `+${formatXp(item.xpEarned)}` : '0'} XP
                </span>
                {item.stars != null && <Stars value={item.stars} size="sm" />}
              </div>
            </Link>
          </li>
        ))}
      </ul>

      {loading && <Spinner />}
      {hasMore && !loading && (
        <Button variant="secondary" className="load-more" onClick={() => void load(filter, page + 1)}>
          Mehr laden
        </Button>
      )}
    </main>
  )
}

export function HistoryDetailPage() {
  const { id } = useParams()
  const [quest, setQuest] = useState<Quest | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    api
      .quest(Number(id))
      .then(setQuest)
      .catch((e) => setError(toApiError(e).message))
  }, [id])

  const duration =
    quest?.startedAt && quest.endedAt
      ? Math.max(1, Math.round((new Date(quest.endedAt).getTime() - new Date(quest.startedAt).getTime()) / 60000))
      : null

  return (
    <main className="page">
      <Link to="/historie" className="back-link">
        ← Historie
      </Link>
      {error && <Alert>{error}</Alert>}
      {!quest && !error && <Spinner />}
      {quest && (
        <>
          <div className="detail-meta">
            <StatusBadge status={quest.status} />
            {quest.endedAt && <span>{formatDate(quest.endedAt)}</span>}
            {duration != null && <span>Dauer: {formatDuration(duration)}</span>}
          </div>
          <QuestCard quest={quest} showSteps={false} />
          <section className="card">
            <h2>Schritte</h2>
            <ul className="detail-steps">
              {quest.steps.map((s) => (
                <li key={s.nr} className={s.done ? 'done' : ''}>
                  <span aria-hidden="true">{s.done ? '✓' : '○'}</span> {s.text}
                </li>
              ))}
            </ul>
          </section>
          {quest.rating && (
            <section className="card">
              <h2>Deine Bewertung</h2>
              <Stars value={quest.rating.stars} />
              {quest.rating.tags.length > 0 && (
                <div className="chips readonly">
                  {quest.rating.tags.map((t) => (
                    <span key={t} className="chip chip-active">
                      {RATING_TAGS.find((x) => x.value === t)?.label ?? t}
                    </span>
                  ))}
                </div>
              )}
              {quest.rating.comment && <blockquote className="comment">„{quest.rating.comment}“</blockquote>}
            </section>
          )}
        </>
      )}
    </main>
  )
}
