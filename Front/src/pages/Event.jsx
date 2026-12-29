import { Link, useParams, useLocation } from 'react-router-dom'
import { useStore, formatDate, categories } from '../api'
import Poster from '../Poster'
import Countdown from '../Countdown'
import Venue from '../Venue'
import { EventList } from '../components'
import { money, t } from '../i18n'

export default function Event() {
  const { state } = useLocation()
  const { events, favorites, toggleFavorite } = useStore()
  const e = events.find(x => x.id === Number(useParams().id))
  if (!e) return <p>{t('Événement introuvable.')} <Link to="/events">{t('Retour')}</Link></p>
  return <>
    <Link to="/events">{t('← Retour')}</Link>
    {state?.expired && <p className="hold urgent" role="alert">{t('Temps écoulé : vos places ont été libérées. Vous pouvez recommencer.')}</p>}
    <section className="banner">
      <div><p>{t(categories[e.category])}</p><h1>{e.title}</h1><p>{formatDate(e.date)}<br />{e.venue}, {e.city}</p><Countdown date={e.date} />
        <Link className="btn" to={`/seats/${e.id}`}>{t('Réserver')} · {money(e.price)}</Link>{' '}
        <button className="ghost" aria-label={t('Favori')} onClick={() => toggleFavorite(e.id)}>{favorites.includes(e.id) ? '♥' : '♡'}</button></div>
      <Poster e={e} />
    </section>
    <h2>{t('Catégories de billets')}</h2>
    <div className="cats tickets">{[['Cat 1', 2], ['Cat 2', 1.5], ['Cat 3', 1]].map(([name, k]) => <Link key={name} to={`/seats/${e.id}`} className="box"><h3>{t(name)}</h3><b>{money(e.price * k)}</b></Link>)}</div>
    <div className="box about"><h3>{t('À propos')}</h3><p>{t('about_desc', { title: e.title, city: e.city, venue: e.venue })}</p>
      <details><summary>{t('Conditions générales')}</summary><ul><li>{t('Chaque personne doit avoir son billet et occuper la place indiquée.')}</li><li>{t('Les mineurs doivent être accompagnés d’un adulte.')}</li><li>{t('En cas d’annulation, le billet est remboursé hors frais de service.')}</li></ul></details></div>
    <Venue key={e.id} e={e} />
    <h2>{t('Vous aimerez aussi')}</h2><EventList items={events.filter(x => x.category === e.category && x.id !== e.id).slice(0, 3)} />
    <div className="sticky"><span>{t('À partir de')} <b>{money(e.price)}</b></span><Link className="btn" to={`/seats/${e.id}`}>{t('Réserver')}</Link></div>
  </>
}
