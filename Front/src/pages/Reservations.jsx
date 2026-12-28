import { Link } from 'react-router-dom'
import { CalendarCheck, User, Heart, Settings, LogOut } from 'lucide-react'
import { events } from '../data'

const menu = [[CalendarCheck, 'Mes réservations'], [User, 'Mon profil'], [Heart, 'Mes favoris'], [Settings, 'Paramètres'], [LogOut, 'Déconnexion']]

export default function Reservations() {
  return <div className="account">
    <nav>{menu.map(([Icon, label], i) => <a key={label} href="#" className={i === 0 ? 'on' : ''}><Icon size={16} /> {label}</a>)}</nav>
    <section>
      <h2>Mes réservations</h2>
      {events.map(e => <div key={e.id} className="box item">
        <img src={e.img} alt="" /><div><b>{e.title}</b><br />{e.date}<br />{e.place}</div>
        <span className="badge">Confirmée</span><Link className="ghost" to="/event">Voir détail →</Link>
      </div>)}
    </section>
  </div>
}
