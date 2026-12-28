import { useEffect, useState } from 'react'

export default function Countdown({ date }) {
  const [now, setNow] = useState(Date.now())
  useEffect(() => { const t = setInterval(() => setNow(Date.now()), 1000); return () => clearInterval(t) }, [])
  const s = Math.max(0, Math.floor((new Date(date) - now) / 1000))
  const parts = [['jours', s / 86400], ['heures', (s % 86400) / 3600], ['min', (s % 3600) / 60], ['sec', s % 60]]
  return <div className="clock">{parts.map(([label, v]) => <b key={label}>{Math.floor(v)}<small>{label}</small></b>)}</div>
}
