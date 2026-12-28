import HoldTimer from '../HoldTimer'
import { money } from '../i18n'
import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useStore } from '../api'

export default function Checkout() {
  const order = useLocation().state
  const { events, setBookings } = useStore()
  const [code, setCode] = useState('')
  const [pay, setPay] = useState('Carte bancaire')
  const navigate = useNavigate()
  const e = events.find(x => x.id === order?.eventId)
  if (!e) return <p>Aucune commande en cours. <Link to="/events">Voir les événements</Link></p>
  const total = code.trim().toUpperCase() === 'MAROC10' ? Math.round(order.total * 0.9) : order.total
  const confirm = () => {
    sessionStorage.removeItem('hold')
    const booking = { ...order, total, id: Date.now() }
    setBookings(b => [booking, ...b])
    navigate('/confirmation', { state: booking })
  }
  return <div className="box col checkout">
    <HoldTimer eventId={e.id} /><h2>Paiement</h2><p><b>{e.title}</b>, {order.count} place(s)</p>
    {!!order.seats?.length && <ul>{order.seats.map(s => <li key={s}>{s}</li>)}</ul>}
    <label>Code promo (essayez MAROC10)<input value={code} onChange={ev => setCode(ev.target.value)} /></label>
    {['Carte bancaire', 'Apple Pay', 'Espèces en point de vente'].map(m => <button key={m} className={m === pay ? 'btn' : 'ghost'} onClick={() => setPay(m)}>{m}</button>)}
    <h2>{money(total)}</h2><button className="btn" onClick={confirm}>Payer (simulation)</button>
  </div>
}
