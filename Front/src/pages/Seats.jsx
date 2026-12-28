import { money } from '../i18n'
import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { useStore, formatDate } from '../api'
import Arena, { zones, stadiumSeats, courtSeats } from '../Arena'
import TangerStadium from '../TangerStadium'
import HoldTimer from '../HoldTimer'

// Démo : les sièges occupés viendront du backend
const seats = Array.from({ length: 336 }, (_, i) => ({ id: i, busy: (i % 24 === 3 || i % 24 === 20) && i >= 96 && i < 240 }))

export default function Seats() {
  const { events } = useStore()
  const e = events.find(x => x.id === Number(useParams().id))
  const [selected, setSelected] = useState([])
  const [picked, setPicked] = useState([])
  const navigate = useNavigate()
  if (!e) return <p>Événement introuvable.</p>
  const zone = id => id < 96 ? ['Or', 2] : id < 216 ? ['Argent', 1.5] : ['Normal', 1]
  // Maroc vs France (id 1) : stade 3D de l'équipe. Bas = x2, Haut = x1
  const is3d = e.id === 1
  const price = seat => e.price * (seat.tier === 'Bas' ? 2 : 1)
  const layout = e.id === 1 || e.category === 'concert' ? null : e.category === 'basket' ? courtSeats : stadiumSeats
  const factor = id => layout ? zones[layout[id].zone][1] : zone(id)[1]
  const total = is3d ? picked.reduce((sum, p) => sum + price(p), 0) : selected.reduce((sum, id) => sum + e.price * factor(id), 0)
  const count = is3d ? picked.length : selected.length
  const toggle = id => setSelected(s => s.includes(id) ? s.filter(x => x !== id) : [...s, id])
  const confirm = () => navigate('/checkout', { state: { eventId: e.id, count, total, seats: picked.map(p => p.label) } })
  return <>
    <Link to={`/events/${e.id}`}>← Retour</Link>
    <HoldTimer eventId={e.id} />
    <div className={`seats-layout ${is3d ? 'wide' : ''}`}>
      <div><h2>Sélection de vos sièges</h2><p><b>{e.title}</b> · {e.venue}, {e.city} · {formatDate(e.date)}</p>
        {is3d ? <TangerStadium onChange={setPicked} /> : layout ? <Arena basket={e.category === 'basket'} seats={layout} selected={selected} toggle={toggle} price={e.price} /> : <><div className="stage">{e.category === 'concert' ? 'SCÈNE' : 'TERRAIN'}</div>
        <div id="map">{seats.map(s => <button key={s.id} disabled={s.busy} aria-label={`Siège ${s.id + 1}`} title={`${zone(s.id)[0]} : ${money(e.price * zone(s.id)[1])}`} className={`seat z${s.id < 96 ? 0 : s.id < 216 ? 96 : 216} ${s.busy ? 'busy' : ''} ${selected.includes(s.id) ? 'sel' : ''}`} onClick={() => toggle(s.id)} />)}</div></>}
        <p><i className="dot" />Disponible <i className="dot sel" />Sélectionné <i className="dot busy" />Occupé</p></div>
      <div className="box summary"><h3>{e.title}</h3><p className="row"><span>{count} place(s)</span><b>{money(total)}</b></p>
        {is3d ? <>
          <p className="legend z0">Tribune basse : {money(e.price * 2)}</p><p className="legend z96">Tribune haute : {money(e.price)}</p>
          <ul>{picked.map(p => <li key={p.id}>{p.label}, {money(price(p))}</li>)}</ul>
        </> : [0, 96, 216].map(i => <p key={i} className={`legend z${i}`}>{zone(i)[0]} : {money(e.price * zone(i)[1])}</p>)}
        <button className="btn" disabled={!count} onClick={confirm}>Passer au paiement</button></div>
    </div>
  </>
}
