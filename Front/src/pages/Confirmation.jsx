import { Link, useLocation } from 'react-router-dom'
import { Check, Home } from 'lucide-react'
import { events } from '../data'

export default function Confirmation() {
  const count = useLocation().state?.count ?? 2
  const e = events[0]
  return <div className="center" style={{ margin: 'auto' }}>
    <div className="check"><Check size={42} /></div>
    <h1 style={{ fontSize: 32 }}>Réservation confirmée !</h1>
    <p>Votre billet a bien été réservé.<br />Un email de confirmation vous a été envoyé.</p>
    <div className="box item"><img src={e.img} alt="" /><div><b>{e.title}</b><br />{e.date}<br />{e.place}</div><p>{count} places<br /><b>{count * e.price} €</b></p></div>
    <Link className="btn" to="/reservations">Voir mes réservations</Link><br /><br />
    <Link className="ghost" to="/"><Home size={15} /> Retour à l’accueil</Link>
  </div>
}
