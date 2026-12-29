import { money, t } from './i18n'
import { Link } from 'react-router-dom'
import { Heart } from 'lucide-react'
import { useStore, formatDate } from './api'
import Poster from './Poster'

export function EventList({ items, empty = t('Aucun événement trouvé.') }) {
  const { favorites, toggleFavorite } = useStore()
  if (!items.length) return <p>{empty} <Link to="/events"><b>{t('Voir les événements')}</b></Link></p>
  return <div className="cats">{items.map(e => <article key={e.id} className="box card">
    <Link to={`/events/${e.id}`}><Poster e={e} /><h3>{e.title}</h3></Link>
    <p>{formatDate(e.date)}<br />{e.venue}, {e.city}</p>
    <div className="row"><b>{money(e.price)}</b>
      <button className="ghost" aria-label={t('Favori')} onClick={() => toggleFavorite(e.id)}><Heart size={16} fill={favorites.includes(e.id) ? 'currentColor' : 'none'} /></button></div>
  </article>)}</div>
}
