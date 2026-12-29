import { Facebook, Twitter, Instagram, Youtube, MapPin, Phone, Mail } from 'lucide-react'
import { t } from './i18n'

// Remplacez ces fichiers par les logos de vos vrais partenaires
const partners = ['atlas', 'zellige', 'sahara', 'argan', 'rif', 'medina']

export default function Footer() {
  return <>
    <div className="bottom"><section className="partners"><h3>{t('Nos partenaires')}</h3><div className="marquee"><div>{[...partners, ...partners].map((p, i) => <span key={i}><img src={`/img/partners/${p}.svg`} alt={p} /></span>)}</div></div></section>
    <footer>
      <div><h4>{t('Siège')}</h4><p><MapPin size={16} /> {t('Tanger, Maroc (adresse à compléter)')}</p></div>
      <div><h4>{t('Contact')}</h4><p><Phone size={16} /> {t('Téléphone, fax, numéro vert : à compléter')}</p><p><Mail size={16} /> contact@arenapass.example</p></div>
      <div><h4>{t('Réseaux sociaux')}</h4><div className="socials">{[[Facebook, 'facebook'], [Twitter, 'x'], [Instagram, 'instagram'], [Youtube, 'youtube']].map(([Icon, n]) =>
        <a key={n} href={`https://${n}.com`} target="_blank" rel="noreferrer" aria-label={n}><Icon size={20} /></a>)}</div></div>
      <small>{t('© 2026 ArenaPass Maroc, projet étudiant. Tous droits réservés.')}</small>
    </footer></div>
  </>
}
