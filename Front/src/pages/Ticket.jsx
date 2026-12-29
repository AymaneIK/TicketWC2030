import { Link, useSearchParams } from 'react-router-dom'
import { Calendar, MapPin, Armchair, User, Tag, Hash, Printer, Share2, ShieldCheck } from 'lucide-react'
import { useState } from 'react'
import { useStore, formatDate, categories } from '../api'
import { money, t } from '../i18n'
import Poster from '../Poster'

export default function Ticket() {
  const [params] = useSearchParams()
  const { events } = useStore()
  const [copied, setCopied] = useState(false)

  const code = params.get('code') || '—'
  const eventId = Number(params.get('event') || 0)
  const seat = params.get('seat') || '—'
  const holder = params.get('holder') || '—'
  const order = params.get('order') || '—'
  const priceParam = params.get('price')
  const e = events.find(x => x.id === eventId)

  const price = priceParam !== null && !Number.isNaN(Number(priceParam)) ? Number(priceParam) : e?.price
  const shareUrl = window.location.href
  const qrSrc = `https://api.qrserver.com/v1/create-qr-code/?size=320x320&data=${encodeURIComponent(shareUrl)}`

  const copyLink = async () => {
    try {
      await navigator.clipboard.writeText(shareUrl)
      setCopied(true)
      setTimeout(() => setCopied(false), 2000)
    } catch {
      // ignore clipboard errors on non-HTTPS previews
    }
  }

  return <div className="ticket-page">
    <div className="ticket-actions no-print">
      <Link className="ghost" to="/account/reservations">{t('← Retour')}</Link>
      <div>
        <button className="ghost" onClick={copyLink}><Share2 size={15} /> {t(copied ? 'Lien copié !' : 'Partager')}</button>
        <button className="btn" onClick={() => window.print()}><Printer size={15} /> {t('Imprimer / PDF')}</button>
      </div>
    </div>

    <article className="epass">
      <div className="epass-hero">
        {e ? <Poster e={e} /> : <div className="epass-fallback">ArenaPass Maroc</div>}
        <div className="epass-hero-overlay">
          <span className="epass-brand">ArenaPass Maroc</span>
          <span className="epass-valid"><ShieldCheck size={14} /> {t('Billet valide')}</span>
        </div>
      </div>

      <div className="epass-body">
        <p className="epass-cat">{e ? t(categories[e.category]) : t('Billet officiel')}</p>
        <h1 className="epass-title">{e ? e.title : params.get('title') || t('Billet ArenaPass')}</h1>

        <div className="epass-meta">
          {e && <div><Calendar size={16} /><span>{formatDate(e.date)}</span></div>}
          {e && <div><MapPin size={16} /><span>{e.venue}, {e.city}</span></div>}
        </div>

        <div className="epass-grid">
          <div className="epass-cell">
            <small><Armchair size={13} /> {t('seat_label')}</small>
            <b>{seat}</b>
          </div>
          <div className="epass-cell">
            <small><User size={13} /> {t('Titulaire')}</small>
            <b>{holder}</b>
          </div>
          <div className="epass-cell">
            <small><Tag size={13} /> {t('Prix')}</small>
            <b>{price !== undefined ? money(price) : '—'}</b>
          </div>
          <div className="epass-cell">
            <small><Hash size={13} /> {t('Commande')}</small>
            <b>#{order}</b>
          </div>
        </div>
      </div>

      <div className="epass-cut" aria-hidden="true"><span /></div>

      <div className="epass-stub">
        <img className="epass-qr" src={qrSrc} alt={t('Billet QR')} />
        <div className="epass-stub-info">
          <small>{t('Code billet')}</small>
          <code className="epass-code">{code}</code>
          <p>{t('Présentez ce QR code à l’entrée avec une pièce d’identité.')}</p>
        </div>
      </div>
    </article>
  </div>
}
