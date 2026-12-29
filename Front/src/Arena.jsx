import { money, t } from './i18n'

export const zones = [['Or', 2, '#d8a92e'], ['Argent', 1.5, '#8f98a8'], ['Normal', 1, '#b9b3c9']]

// Football : anneaux ovales. Basket : gradins rectangulaires autour du parquet.
function build(basket) {
  const seats = []
  const rings = basket ? 5 : 8
  for (let r = 0; r < rings; r++) {
    const zone = r < (basket ? 1 : 2) ? 0 : r < (basket ? 3 : 5) ? 1 : 2
    const rx = (basket ? 205 : 235) + r * 20, ry = (basket ? 125 : 155) + r * (basket ? 20 : 19)
    const count = Math.floor((rx + ry) / (basket ? 9 : 7))
    for (let i = 0; i < count; i++) {
      const a = (i + 0.5) / count * 2 * Math.PI, c = Math.cos(a), s = Math.sin(a)
      if (Math.abs(c) < 0.07 || Math.abs(s) < 0.07) continue // allées
      const k = basket ? 1 / Math.max(Math.abs(c), Math.abs(s)) * 0.9 : 1
      seats.push({ id: seats.length, zone, x: 450 + rx * c * k, y: 320 + ry * s * k })
    }
  }
  return seats
}
export const stadiumSeats = build(false), courtSeats = build(true)

export default function Arena({ basket, seats, selected, toggle, price }) {
  return <svg className="arena" viewBox="0 0 900 640" role="group" aria-label={t('Plan de la salle')}>
    <g fill="none" stroke="#fff" strokeWidth="2">
      {basket ? <><rect x="300" y="230" width="300" height="180" fill="#c98a4b" /><path d="M450 230V410M300 270h60v100h-60M600 270h-60v100h60" /><circle cx="450" cy="320" r="32" /></>
        : <><rect x="300" y="225" width="300" height="190" rx="4" fill="#1f8f45" /><path d="M450 225V415M300 270h45v100h-45M600 270h-45v100h45" /><circle cx="450" cy="320" r="40" /></>}
    </g>
    <g className="stands"><text x="450" y="14">{t('Tribune Nord')}</text><text x="450" y="636">{t('Tribune Sud')}</text><text x="16" y="320" transform="rotate(-90 16 320)">{t('Ouest')}</text><text x="884" y="320" transform="rotate(90 884 320)">{t('Est')}</text></g>
    {seats.map(s => <circle key={s.id} cx={s.x} cy={s.y} r="6.5" role="button" tabIndex={s.busy ? -1 : 0} aria-label={t('Place {n}', { n: s.id + 1 })}
      fill={s.busy ? '#555' : selected.includes(s.id) ? '#c1122f' : zones[s.zone][2]} className={selected.includes(s.id) ? 'picked' : ''}
      onClick={() => !s.busy && toggle(s.id)} onKeyDown={k => k.key === 'Enter' && !s.busy && toggle(s.id)}>
      <title>{s.busy ? t('Occupé') : `${t(zones[s.zone][0])} : ${money(price * zones[s.zone][1])}`}</title>
    </circle>)}
  </svg>
}
