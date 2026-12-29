import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { useStore, categories, formatDate } from '../api'
import { EventList } from '../components'
import Poster from '../Poster'
import Countdown from '../Countdown'
import { t } from '../i18n'

export default function Home() {
  const { events } = useStore()
  const [i, setI] = useState(0)
  const [cat, setCat] = useState('football')
  const featured = [events[0], events[10], events[1]].filter(Boolean)
  const e = featured[i]
  useEffect(() => { const t = setTimeout(() => setI((i + 1) % featured.length), 7000); return () => clearTimeout(t) }, [i])
  if (!e) return <p>{t('Aucun événement pour le moment.')}</p>
  return <>
    <section className="banner">
      <div><p>{t('Le Maroc vibre en live')}</p><h1>{e.title}</h1><p>{formatDate(e.date)}, {e.city}</p><Countdown date={e.date} />
        <Link className="btn" to={`/events/${e.id}`}>{t('Voir l’événement')}</Link>
        <div className="bars">{featured.map((f, n) => <button key={f.id} aria-label={f.title} onClick={() => setI(n)}>{n === i ? <i /> : n < i && <em />}</button>)}</div></div>
      <Poster e={e} />
    </section>
    <div className="filters">{Object.entries(categories).map(([key, name]) => <button key={key} className={key === cat ? 'btn' : 'ghost'} onClick={() => setCat(key)}>{t(name)}</button>)}</div>
    <EventList items={events.filter(x => x.category === cat)} />
  </>
}
