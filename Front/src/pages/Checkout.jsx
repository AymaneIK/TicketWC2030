import HoldTimer from '../HoldTimer'
import { money } from '../i18n'
import { useEffect, useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { api, useStore, toBooking } from '../api'

export default function Checkout() {
  const order = useLocation().state
  const { events } = useStore()
  const [reservation, setReservation] = useState()
  const [code, setCode] = useState('')
  const [pay, setPay] = useState('Carte bancaire')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const navigate = useNavigate()
  const e = events.find(x => x.id === order?.eventId)
  useEffect(() => { if (order) api(`/bookings/${order.reservationId}`).then(setReservation).catch(x => setError(x.message)) }, [])

  if (!e || (reservation && reservation.status !== 'PENDING')) return <p>Aucune commande en cours. <Link to="/events">Voir les événements</Link></p>
  if (!reservation) return <p>{error || 'Chargement…'}</p>
  const booking = toBooking(reservation)
  const promo = code.trim().toUpperCase() === 'MAROC10'
  const total = promo ? booking.total * 0.9 : booking.total
  const confirm = async () => {
    setBusy(true); setError('')
    try {
      const done = await api(`/bookings/${reservation.id}/confirm${promo ? '?promo=MAROC10' : ''}`, { method: 'POST' })
      navigate('/confirmation', { replace: true, state: toBooking(done) })
    } catch (x) {
      setError(x.status === 403 ? 'Votre tour a expiré. Retournez choisir vos places.' : x.message); setBusy(false)
    }
  }
  const cancel = () => api(`/bookings/${reservation.id}/cancel`, { method: 'POST' }).catch(() => {})
    .then(() => navigate(`/events/${e.id}`, { replace: true }))
  return <div className="box col checkout">
    <HoldTimer deadline={order.deadline} duration={order.duration} onExpire={() => navigate(`/events/${e.id}`, { replace: true, state: { expired: true } })} />
    <h2>Paiement</h2><p><b>{e.title}</b>, {booking.count} place(s)</p>
    <ul>{booking.seats.map(s => <li key={s}>{s}</li>)}</ul>
    <label>Code promo (essayez MAROC10)<input value={code} onChange={ev => setCode(ev.target.value)} /></label>
    {['Carte bancaire', 'Apple Pay', 'Espèces en point de vente'].map(m => <button key={m} className={m === pay ? 'btn' : 'ghost'} onClick={() => setPay(m)}>{m}</button>)}
    <h2>{money(total)}</h2>
    {error && <p className="hold urgent" role="alert">{error}</p>}
    <button className="btn" disabled={busy} onClick={confirm}>Payer (simulation)</button>
    <button className="ghost" onClick={cancel}>Annuler la réservation</button>
  </div>
}
