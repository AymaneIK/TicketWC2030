import { useEffect, useState } from 'react'
import { createPortal } from 'react-dom'
import { useParams } from 'react-router-dom'

const DURATION = 10000 // 10 secondes
const PEOPLE = 248     // personnes devant vous au départ

export default function WaitingRoom({ children }) {
  const { id } = useParams()
  // Si vos places sont déjà bloquées (retour du paiement), pas de nouvelle file
  const [done, setDone] = useState(() => {
    const hold = JSON.parse(sessionStorage.getItem('hold') || 'null')
    return hold?.eventId === Number(id) && hold.until > Date.now()
  })
  const [elapsed, setElapsed] = useState(0)

  useEffect(() => {
    if (done) return
    const start = Date.now()
    const timer = setInterval(() => {
      const ms = Date.now() - start
      setElapsed(ms)
      if (ms >= DURATION) setDone(true)
    }, 100)
    return () => clearInterval(timer)
  }, [done])

  if (done) return children

  const progress = Math.min(elapsed / DURATION, 1)

  return <div className="queue box">
    <div className="queue-spinner" />
    <h2>Vous êtes dans la file d’attente</h2>
    <p>Ne fermez pas cette page, votre tour arrive.</p>
    <div className="queue-stats">
      <div><b>{Math.ceil(PEOPLE * (1 - progress))}</b><span>personnes devant vous</span></div>
      <div><b>{Math.ceil((DURATION * (1 - progress)) / 1000)} s</b><span>temps restant</span></div>
    </div>
    <div className="queue-bar" role="progressbar" aria-valuenow={Math.round(progress * 100)}>
      <i style={{ width: `${progress * 100}%` }} />
    </div>
    {createPortal(<button className="queue-skip" onClick={() => setDone(true)}>passer</button>, document.body)}
  </div>
}
