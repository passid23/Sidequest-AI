import { useCallback, useEffect, useState } from 'react'
import { api, toApiError, type ApiError } from '../../api/client'
import { formatXp } from '../../api/labels'
import type { CompleteResponse, Quest, QuestRequest, RejectReason } from '../../api/types'
import { useAuth } from '../../auth/AuthContext'
import { readStorage, useOnline, writeStorage } from '../../components/hooks'
import { cacheActiveQuest, cachedActiveQuest, flushSteps, queueStep, withPendingSteps } from '../../components/offlineSteps'
import { Alert, Button, Spinner } from '../../components/ui'
import { QuestForm, type FormValues, type Location } from './QuestForm'
import { ActiveQuestView, CompleteSheet, MapsLink, QuestCard, RejectSheet, SuccessScreen } from './QuestViews'

const FORM_KEY = 'sidequest.lastForm'

type GenerateInput = QuestRequest | { searchId: number }

type View =
  | { kind: 'loading' }
  | { kind: 'form' }
  | { kind: 'generating' }
  | { kind: 'proposal'; quest: Quest }
  | { kind: 'genError'; message: string; action: 'retry' | 'change'; input: GenerateInput }
  | { kind: 'active'; quest: Quest }
  | { kind: 'success'; result: CompleteResponse }

export function HomePage() {
  const { me, refresh } = useAuth()
  const online = useOnline()
  const [view, setView] = useState<View>({ kind: 'loading' })
  const [alert, setAlert] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)
  const [offline, setOffline] = useState(false)
  const [location, setLocation] = useState<Location | null>(null)
  const [values, setValues] = useState<FormValues>(() =>
    readStorage<FormValues>(FORM_KEY, {
      timeMinutes: 120,
      budgetPerPerson: me?.preferences.defaultBudget ?? 10,
      groupSize: 1,
      mood: null,
      setting: 'EGAL',
    }),
  )
  const [rejectOpen, setRejectOpen] = useState(false)
  const [rejecting, setRejecting] = useState(false)
  const [starting, setStarting] = useState(false)
  const [completeOpen, setCompleteOpen] = useState(false)

  const showActive = useCallback((quest: Quest) => {
    cacheActiveQuest(quest)
    setView({ kind: 'active', quest: withPendingSteps(quest) })
  }, [])

  // Beim Öffnen: läuft schon eine Quest? (auch nach Neuladen oder offline)
  useEffect(() => {
    let cancelled = false
    api
      .active()
      .then(async (res) => {
        if (cancelled) return
        if (res.autoEndedTitle) setNotice(`Deine Quest „${res.autoEndedTitle}“ wurde automatisch beendet.`)
        if (res.quest) {
          showActive(res.quest)
          try {
            const synced = await flushSteps(res.quest.id)
            if (synced && !cancelled) showActive(synced)
          } catch {
            if (!cancelled) setOffline(true)
          }
        } else {
          cacheActiveQuest(null)
          setView({ kind: 'form' })
        }
      })
      .catch((e: ApiError) => {
        if (cancelled) return
        const cached = e.isNetwork ? cachedActiveQuest() : null
        if (cached) {
          setOffline(true)
          setView({ kind: 'active', quest: withPendingSteps(cached) })
        } else {
          setAlert(toApiError(e).message)
          setView({ kind: 'form' })
        }
      })
    return () => {
      cancelled = true
    }
  }, [showActive])

  // Wieder online: gemerkte Haken nachsenden
  const activeId = view.kind === 'active' ? view.quest.id : null
  useEffect(() => {
    if (!online || activeId === null) return
    flushSteps(activeId)
      .then((synced) => {
        setOffline(false)
        if (synced) showActive(synced)
      })
      .catch(() => setOffline(true))
  }, [online, activeId, showActive])

  // Zuletzt verwendete Werte (ohne Standort) für den nächsten Besuch merken
  useEffect(() => writeStorage(FORM_KEY, values), [values])

  const generate = async (input: GenerateInput) => {
    setAlert(null)
    setView({ kind: 'generating' })
    try {
      setView({ kind: 'proposal', quest: await api.generate(input) })
    } catch (e) {
      const err = toApiError(e)
      if (err.code === 'ACTIVE_QUEST') {
        // z. B. in einem anderen Tab gestartet: aktive Quest anzeigen
        const res = await api.active().catch(() => null)
        if (res?.quest) showActive(res.quest)
        else setView({ kind: 'form' })
      } else if (err.code === 'NO_PLACES' || err.code === 'LIMIT_REACHED') {
        setView({ kind: 'genError', message: err.message, action: 'change', input })
      } else if (err.isNetwork) {
        setAlert(err.message)
        setView({ kind: 'form' })
      } else {
        setView({ kind: 'genError', message: err.message, action: 'retry', input })
      }
    }
  }

  const submitForm = () => {
    if (!location || !values.mood) return
    void generate({
      lat: location.lat,
      lon: location.lon,
      timeMinutes: values.timeMinutes,
      budgetPerPerson: values.budgetPerPerson,
      groupSize: values.groupSize,
      mood: values.mood,
      setting: values.setting,
    })
  }

  const reject = async (quest: Quest, reason: RejectReason | null) => {
    setRejecting(true)
    try {
      const res = await api.reject(quest.id, reason)
      setRejectOpen(false)
      if (res.limitReached) {
        setView({
          kind: 'genError',
          message: 'Ändere deine Angaben, um neue Ideen zu bekommen.',
          action: 'change',
          input: { searchId: res.searchId },
        })
      } else {
        void generate({ searchId: res.searchId })
      }
    } catch (e) {
      setRejectOpen(false)
      setAlert(toApiError(e).message)
    } finally {
      setRejecting(false)
    }
  }

  const start = async (quest: Quest) => {
    setStarting(true)
    setAlert(null)
    try {
      showActive(await api.start(quest.id))
    } catch (e) {
      setAlert(toApiError(e).message)
    } finally {
      setStarting(false)
    }
  }

  const toggleStep = async (quest: Quest, nr: number, done: boolean) => {
    const updated = { ...quest, steps: quest.steps.map((s) => (s.nr === nr ? { ...s, done } : s)) }
    setView({ kind: 'active', quest: updated })
    cacheActiveQuest(updated)
    try {
      await api.setStep(quest.id, nr, done)
      setOffline(false)
    } catch (e) {
      const err = toApiError(e)
      if (err.isNetwork) {
        queueStep(quest.id, nr, done)
        setOffline(true)
      } else {
        setView({ kind: 'active', quest })
        cacheActiveQuest(quest)
        setAlert(err.message)
      }
    }
  }

  const cancel = async (quest: Quest) => {
    await api.cancel(quest.id)
    cacheActiveQuest(null)
    setView({ kind: 'form' })
  }

  const completed = (result: CompleteResponse) => {
    setCompleteOpen(false)
    cacheActiveQuest(null)
    setView({ kind: 'success', result })
    void refresh()
  }

  return (
    <main className="page home">
      <header className="home-header">
        <h1 className="home-title">{view.kind === 'active' ? 'Deine Sidequest' : 'Was machst du heute?'}</h1>
        {me && (
          <div className="level-chip" title={`${formatXp(me.totalXp)} XP`}>
            <span>Lvl {me.level}</span>
            <small>{formatXp(me.totalXp)} XP</small>
          </div>
        )}
      </header>

      {alert && <Alert>{alert}</Alert>}
      {notice && (
        <Alert kind="info" action={<button type="button" className="link-btn" onClick={() => setNotice(null)}>OK</button>}>
          {notice}
        </Alert>
      )}

      {view.kind === 'loading' && <Spinner />}

      {view.kind === 'form' && (
        <QuestForm values={values} onChange={setValues} location={location} onLocation={setLocation} onSubmit={submitForm} />
      )}

      {view.kind === 'generating' && (
        <div className="generating">
          <Spinner label="Deine Sidequest wird erstellt …" />
          <p className="muted">Die KI sucht echte Orte in deiner Nähe – das kann bis zu einer Minute dauern.</p>
        </div>
      )}

      {view.kind === 'genError' && (
        <div className="gen-error card">
          <p>{view.message}</p>
          {view.action === 'retry' ? (
            <div className="row">
              <Button onClick={() => void generate(view.input)}>Erneut versuchen</Button>
              <Button variant="ghost" onClick={() => setView({ kind: 'form' })}>
                Angaben ändern
              </Button>
            </div>
          ) : (
            <Button onClick={() => setView({ kind: 'form' })}>Angaben ändern</Button>
          )}
        </div>
      )}

      {view.kind === 'proposal' && (
        <>
          <QuestCard quest={view.quest} />
          <MapsLink quest={view.quest} />
          <div className="proposal-actions">
            <Button className="btn-big" onClick={() => void start(view.quest)} loading={starting}>
              Quest starten
            </Button>
            <Button variant="secondary" onClick={() => setRejectOpen(true)} disabled={starting}>
              Andere Quest
            </Button>
          </div>
          {rejectOpen && (
            <RejectSheet loading={rejecting} onClose={() => !rejecting && setRejectOpen(false)} onReject={(r) => void reject(view.quest, r)} />
          )}
        </>
      )}

      {view.kind === 'active' && (
        <>
          <ActiveQuestView
            quest={view.quest}
            offline={offline}
            onToggleStep={(nr, done) => void toggleStep(view.quest, nr, done)}
            onComplete={() => setCompleteOpen(true)}
            onCancel={() => cancel(view.quest)}
          />
          {completeOpen && <CompleteSheet quest={view.quest} onClose={() => setCompleteOpen(false)} onCompleted={completed} />}
        </>
      )}

      {view.kind === 'success' && <SuccessScreen result={view.result} onDone={() => setView({ kind: 'form' })} />}
    </main>
  )
}
