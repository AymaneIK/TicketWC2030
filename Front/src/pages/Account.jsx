import { money } from '../i18n'
import { Link, NavLink, useLocation } from 'react-router-dom'
import { useStore, formatDate } from '../api'
import { EventList } from '../components'
import Poster from '../Poster'

export function Confirmation() {
  const booking = useLocation().state
  const e = useStore().events.find(x => x.id === booking?.eventId)
  if (!e) return <p>Aucune réservation récente. <Link to="/events">Voir les événements</Link></p>
  return <div className="center" style={{ margin: 'auto' }}><div className="check">✓</div><h2>Réservation confirmée !</h2>
    <div className="box"><b>{e.title}</b><br />{formatDate(e.date)}<br />{booking.count} place(s), {money(booking.total)}</div><br />
    <Link className="btn" to="/account/reservations">Voir mes réservations</Link></div>
}

export default function Account({ tab }) {
  const { events, favorites, bookings, setBookings, user, setUser } = useStore()
  const field = (key, label) => <label>{label}<input value={user[key]} onChange={ev => setUser({ ...user, [key]: ev.target.value })} /></label>
  return <div className="account">
    <nav>{[['reservations', 'Mes réservations'], ['profile', 'Mon profil'], ['favorites', 'Mes favoris'], ['settings', 'Paramètres']].map(([to, l]) =>
      <NavLink key={to} to={`/account/${to}`} className={({ isActive }) => isActive ? 'on' : ''}>{l}</NavLink>)}</nav>
    <section>
      {tab === 'reservations' && <><h2>Mes réservations</h2>{!bookings.length && <p>Aucune réservation. <Link to="/events">Voir les événements</Link></p>}
        {bookings.map(b => { const e = events.find(x => x.id === b.eventId); return e && <div key={b.id} className="box item"><div className="mini"><Poster e={e} /></div>
          <div><b>{e.title}</b><br />{formatDate(e.date)}<br />{b.count} place(s), {money(b.total)}{b.seats?.map(s => <small key={s} style={{ display: 'block' }}>{s}</small>)}</div>
          <img className="qr" alt="Billet QR" src={`https://api.qrserver.com/v1/create-qr-code/?size=300x300&data=ARENAPASS-${b.id}`} />
          <button className="ghost" onClick={() => setBookings(x => x.map(y => y.id === b.id ? { ...y, resale: !y.resale } : y))}>{b.resale ? 'Retirer de la revente' : 'Revendre'}</button>
          <button className="ghost" onClick={() => setBookings(x => x.filter(y => y.id !== b.id))}>Annuler</button></div> })}</>}
      {tab === 'profile' && <div className="col"><h2>Mon profil</h2>{field('name', 'Nom')}{field('email', 'E-mail')}{field('city', 'Ville')}<p>Enregistré automatiquement dans ce navigateur.</p></div>}
      {tab === 'favorites' && <><h2>Mes favoris</h2><EventList items={events.filter(e => favorites.includes(e.id))} empty="Aucun favori pour le moment." /></>}
      {tab === 'settings' && <div className="col"><h2>Paramètres</h2><button className="ghost" onClick={() => { localStorage.clear(); location.reload() }}>Effacer mes données locales</button></div>}
    </section>
  </div>
}
