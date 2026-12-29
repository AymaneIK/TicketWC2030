import { useEffect, useState } from 'react'
import { t } from './i18n'

// Temps restant avant que le serveur libère les places réservées
export default function HoldTimer({ deadline, duration, onExpire, label }) {
  const [now, setNow] = useState(Date.now())
  useEffect(() => { const i = setInterval(() => setNow(Date.now()), 500); return () => clearInterval(i) }, [])
  const left = Math.max(0, Math.ceil((deadline - now) / 1000))
  useEffect(() => { if (!left) onExpire() }, [left])
  return <div className={`hold ${left < 20 ? 'urgent' : ''}`} role="timer">
    <span>{label || t('Temps restant pour payer')}</span><b>{Math.floor(left / 60)}:{String(left % 60).padStart(2, '0')}</b>
    <i style={{ width: `${Math.min(100, left * 1000 / duration * 100)}%` }} />
  </div>
}
