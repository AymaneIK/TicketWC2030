import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'

// Démo côté navigateur : le vrai blocage des places doit être fait par Spring Boot
export default function HoldTimer({ eventId }) {
  const [until] = useState(() => {
    const saved = JSON.parse(sessionStorage.getItem('hold') || 'null')
    if (saved?.eventId === eventId && saved.until > Date.now()) return saved.until
    const next = Date.now() + 5 * 60 * 1000
    sessionStorage.setItem('hold', JSON.stringify({ eventId, until: next }))
    return next
  })
  const [now, setNow] = useState(Date.now())
  const navigate = useNavigate()
  useEffect(() => { const t = setInterval(() => setNow(Date.now()), 500); return () => clearInterval(t) }, [])
  const left = Math.max(0, Math.ceil((until - now) / 1000))
  useEffect(() => {
    if (left) return
    sessionStorage.removeItem('hold')
    navigate(`/events/${eventId}`, { replace: true, state: { expired: true } })
  }, [left])
  return <div className={`hold ${left < 60 ? 'urgent' : ''}`} role="timer">
    <span>Temps restant pour réserver</span><b>{Math.floor(left / 60)}:{String(left % 60).padStart(2, '0')}</b>
    <i style={{ width: `${left / 3}%` }} />
  </div>
}
