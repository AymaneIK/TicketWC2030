import { money, t } from '../i18n'
import { Link } from 'react-router-dom'
import { useStore, useBookings } from '../api'
import Poster from '../Poster'

export default function Resale() {
  const { events } = useStore()
  const { bookings = [] } = useBookings()
  const listed = bookings.filter(b => b.resale)
  return <><h2>{t('Revente entre fans')}</h2><p>{t('Les billets mis en revente au prix d’achat.')}</p>
    {!listed.length && <p>{t('Aucun billet en revente.')} <Link to="/account/reservations"><b>{t('Mettre un billet en vente')}</b></Link></p>}
    {listed.map(b => { const e = events.find(x => x.id === b.eventId); return e && <div key={b.id} className="box item"><div className="mini"><Poster e={e} /></div>
      <div><b>{e.title}</b><br />{t('seats_count', { count: b.count })}</div><b>{money(b.total)}</b></div> })}</>
}
