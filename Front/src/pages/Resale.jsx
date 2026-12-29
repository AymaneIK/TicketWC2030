import { money, t } from '../i18n'
import { Link } from 'react-router-dom'
import { useStore, useResaleListings, formatDate } from '../api'
import Poster from '../Poster'

export default function Resale() {
  const { events } = useStore()
  const { listings, error } = useResaleListings()
  return <><h2>{t('Revente entre fans')}</h2><p>{t('Les billets mis en revente au prix d’achat.')}</p>
    {error && <p className="hold urgent" role="alert">{error}</p>}
    {!listings ? <p>{t('Chargement…')}</p> : !listings.length && <p>{t('Aucun billet en revente.')} <Link to="/account/reservations"><b>{t('Mettre un billet en vente')}</b></Link></p>}
    {listings?.map(b => { const e = events.find(x => x.id === b.eventId); return e && <div key={b.id} className="box item"><div className="mini"><Poster e={e} /></div>
      <div><b>{e.title}</b><br />{formatDate(e.date)}<br />{t('seats_count', { count: b.count })}{b.seats.map(s => <small key={s} style={{ display: 'block' }}>{s}</small>)}</div><b>{money(b.total)}</b></div> })}</>
}
