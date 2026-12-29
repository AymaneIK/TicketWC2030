import { useState } from 'react'
import { money, t } from '../i18n'
import { Link, useNavigate } from 'react-router-dom'
import { api, useStore, useResaleListings, formatDate, toBooking } from '../api'
import Identity from '../Identity'
import Poster from '../Poster'

export default function Resale() {
  const { events, user } = useStore()
  const { listings, error, reload } = useResaleListings()
  const [failure, setFailure] = useState('')
  const [busyId, setBusyId] = useState(null)
  const [needLogin, setNeedLogin] = useState(false)
  const navigate = useNavigate()

  const buy = async b => {
    if (!user.id) { setNeedLogin(true); return }
    setBusyId(b.id); setFailure('')
    try {
      const done = await api(`/bookings/${b.id}/resale/buy?buyerId=${user.id}`, { method: 'POST' })
      navigate('/confirmation', { state: toBooking(done) })
    } catch (x) {
      setFailure(x.message)
      setBusyId(null)
      reload()
    }
  }

  const remove = id => {
    setFailure('')
    api(`/bookings/${id}/resale`, { method: 'POST' }).then(reload).catch(x => setFailure(x.message))
  }

  return <><h2>{t('Revente entre fans')}</h2><p>{t('Les billets mis en revente au prix d’achat.')}</p>
    {(error || failure) && <p className="hold urgent" role="alert">{error || failure}</p>}
    {needLogin && !user.id && <Identity title={t('Identifiez-vous pour acheter')} />}
    {!listings ? <p>{t('Chargement…')}</p> : !listings.length && <p>{t('Aucun billet en revente.')} <Link to="/account/reservations"><b>{t('Mettre un billet en vente')}</b></Link></p>}
    {listings?.map(b => {
      const e = events.find(x => x.id === b.eventId)
      const isMine = user.id && b.userId === user.id
      return e && <div key={b.id} className="box item"><div className="mini"><Poster e={e} /></div>
        <div><b>{e.title}</b><br />{formatDate(e.date)}<br />{t('seats_count', { count: b.count })}{b.seats.map(s => <small key={s} style={{ display: 'block' }}>{s}</small>)}</div>
        <b>{money(b.total)}</b>
        {isMine
          ? <button className="ghost" onClick={() => remove(b.id)}>{t('Retirer de la revente')}</button>
          : <button className="btn" disabled={busyId === b.id} onClick={() => buy(b)}>{t('Acheter')}</button>}
      </div>
    })}</>
}
