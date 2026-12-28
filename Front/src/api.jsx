import { createContext, useContext, useEffect, useState } from 'react'
// Plus tard : remplacer par l'URL Spring Boot, ex. http://localhost:8080/api/events
const EVENTS_URL = '/data/events.json'
export const categories = { football: 'Football', basket: 'Basket', concert: 'Concerts' }
export const formatDate = d => new Date(d).toLocaleString('fr-MA', { dateStyle: 'long', timeStyle: 'short' })

function useStored(key, initial) {
  const [value, set] = useState(() => { try { return JSON.parse(localStorage.getItem(key)) ?? initial } catch { return initial } })
  useEffect(() => localStorage.setItem(key, JSON.stringify(value)), [key, value])
  return [value, set]
}
const Store = createContext()
export const useStore = () => useContext(Store)
export function StoreProvider({ children }) {
  const [events, setEvents] = useState(null)
  const [error, setError] = useState(false)
  const [favorites, setFavorites] = useStored('favorites', [])
  const [bookings, setBookings] = useStored('bookings', [])
  const [user, setUser] = useStored('user', { name: '', email: '', city: '' })
  useEffect(() => { fetch(EVENTS_URL).then(r => r.ok ? r.json() : Promise.reject()).then(setEvents).catch(() => setError(true)) }, [])
  if (error) return <main>Impossible de charger les événements. Rechargez la page.</main>
  if (!events) return <main>Chargement…</main>
  const toggleFavorite = id => setFavorites(f => f.includes(id) ? f.filter(x => x !== id) : [...f, id])
  return <Store.Provider value={{ events, favorites, toggleFavorite, bookings, setBookings, user, setUser }}>{children}</Store.Provider>
}
