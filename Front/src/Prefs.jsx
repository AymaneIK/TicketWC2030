import { useState } from 'react'
import { getPref, t } from './i18n'

export default function Prefs({ onClose, onApply }) {
  const [lang, setLang] = useState(getPref('lang', 'fr'))
  const [currency, setCurrency] = useState(getPref('currency', 'MAD'))
  const group = (title, options, value, set) => <><h3>{t(title)}</h3><div className="filters">{options.map(([k, label]) =>
    <button key={k} className={k === value ? 'btn' : 'ghost'} onClick={() => set(k)}>{label}</button>)}</div></>
  return <div className="overlay" onClick={onClose}>
    <div className="box modal" role="dialog" aria-modal="true" onClick={e => e.stopPropagation()}>
      <h2>{t('Préférences')}</h2>
      {group('Langue', [['fr', 'Français'], ['en', 'English'], ['ar', 'العربية']], lang, setLang)}
      {group('Devise', [['MAD', 'MAD'], ['EUR', 'EUR €'], ['USD', 'USD $']], currency, setCurrency)}
      <button className="btn" onClick={() => { localStorage.setItem('lang', lang); localStorage.setItem('currency', currency); onApply() }}>{t('Appliquer')}</button>
    </div>
  </div>
}
