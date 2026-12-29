import { useEffect, useState } from 'react'
import { t } from './i18n'

export default function Countdown({ date }) {
  const [now, setNow] = useState(Date.now())
  useEffect(() => { const i = setInterval(() => setNow(Date.now()), 1000); return () => clearInterval(i) }, [])
  const s = Math.max(0, Math.floor((new Date(date) - now) / 1000))
  const parts = [['jours', s / 86400], ['heures', (s % 86400) / 3600], ['min', (s % 3600) / 60], ['sec', s % 60]]
  return <div className="clock">{parts.map(([label, v]) => <b key={label}>{Math.floor(v)}<small>{t(label)}</small></b>)}</div>
}
