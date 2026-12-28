import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { useStore, categories } from '../api'
import { EventList } from '../components'

export default function Events() {
  const { events } = useStore()
  const [params, setParams] = useSearchParams()
  const cat = params.get('cat'), q = (params.get('q') || '').toLowerCase()
  const [city, setCity] = useState('')
  const [sort, setSort] = useState('date')
  const items = events.filter(e => !city || e.city === city).filter(e => (!cat || e.category === cat) && `${e.title} ${e.city} ${e.venue}`.toLowerCase().includes(q)).sort((a, b) => sort === 'price' ? a.price - b.price : a.date.localeCompare(b.date))
  return <>
    <h2>Événements</h2>
    <p className="filters">{[['', 'Tous'], ...Object.entries(categories)].map(([key, name]) =>
      <button key={key} className={(cat || '') === key ? 'btn' : 'ghost'} onClick={() => setParams(key ? { cat: key } : {})}>{name}</button>)}</p>
    <div className="filters"><select aria-label="Ville" value={city} onChange={e => setCity(e.target.value)}><option value="">Toutes les villes</option>{[...new Set(events.map(e => e.city))].map(c => <option key={c}>{c}</option>)}</select>
      <select aria-label="Tri" value={sort} onChange={e => setSort(e.target.value)}><option value="date">Par date</option><option value="price">Par prix</option></select></div>
    <EventList items={items} />
  </>
}
