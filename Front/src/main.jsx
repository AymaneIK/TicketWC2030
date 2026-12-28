import WaitingRoom from './WaitingRoom'
import { User, Sun, Moon } from 'lucide-react'
import { useLocation } from 'react-router-dom'
import Prefs from './Prefs'
import Footer from './Footer'
import { getPref, t } from './i18n'
import { useEffect, useState } from 'react'
import Checkout from './pages/Checkout'
import Resale from './pages/Resale'
import { createRoot } from 'react-dom/client'
import { BrowserRouter, Routes, Route, Link, useNavigate } from 'react-router-dom'
import { Ticket } from 'lucide-react'
import { StoreProvider, api } from './api'
import Home from './pages/Home'
import Events from './pages/Events'
import Event from './pages/Event'
import Seats from './pages/Seats'
import Account, { Confirmation } from './pages/Account'
import './style.css'

function Shell() {
  const [open, setOpen] = useState(false)
  const [, setVersion] = useState(0)
  const { pathname } = useLocation()
  const lang = getPref('lang', 'fr')
  useEffect(() => { document.documentElement.dir = lang === 'ar' ? 'rtl' : 'ltr' }, [lang])
  useEffect(() => { window.scrollTo(0, 0) }, [pathname])
  // En quittant la réservation, on libère sa place dans la file
  useEffect(() => {
    const admitted = sessionStorage.getItem('admitted')
    if (!admitted || /^\/(seats|checkout)/.test(pathname)) return
    sessionStorage.removeItem('admitted')
    api(`/bookings/admission/${admitted}`, { method: 'DELETE' }).catch(() => {})
  }, [pathname])
  return <>
    <Header openPrefs={() => setOpen(true)} />
    <main key={pathname + lang + getPref('currency', 'MAD')} className="page"><AppRoutes /></main>
    <Footer />
    {open && <Prefs onClose={() => setOpen(false)} onApply={() => { setOpen(false); setVersion(v => v + 1) }} />}
  </>
}

function Header({ openPrefs }) {
  const [dark, setDark] = useState(() => localStorage.getItem('theme') === 'dark')
  useEffect(() => { document.documentElement.dataset.theme = dark ? 'dark' : 'light'; localStorage.setItem('theme', dark ? 'dark' : 'light') }, [dark])
  const navigate = useNavigate()
  return <header>
    <Link to="/" className="logo"><Ticket size={32} color="#7a0c1e" />ArenaPass Maroc</Link>
    <Link to="/events">{t('Événements')}</Link><Link to="/resale">{t('Revente')}</Link><Link to="/about">{t('À propos')}</Link>
    <input placeholder="Rechercher (ville, artiste…)" aria-label="Rechercher" onChange={e => navigate(`/events?q=${encodeURIComponent(e.target.value)}`, { replace: true })} />
    <button className="switch" role="switch" aria-checked={dark} aria-label="Mode sombre" onClick={() => setDark(!dark)}><i>{dark ? <Moon size={13} /> : <Sun size={13} />}</i></button>
    <button className="ghost" onClick={openPrefs}>{getPref('currency', 'MAD')} | {getPref('lang', 'fr').toUpperCase()}</button>
    <Link to="/account/profile" className="avatar" aria-label="Mon compte"><User size={20} /></Link>
  </header>
}
const AppRoutes = () => <Routes>
      <Route path="/" element={<Home />} />
      <Route path="/events" element={<Events />} />
      <Route path="/events/:id" element={<Event />} />
      <Route path="/seats/:id" element={<WaitingRoom><Seats /></WaitingRoom>} />
      <Route path="/confirmation" element={<Confirmation />} />
      {['reservations', 'profile', 'favorites', 'settings'].map(t => <Route key={t} path={`/account/${t}`} element={<Account tab={t} />} />)}
      <Route path="/checkout" element={<Checkout />} />
      <Route path="/resale" element={<Resale />} />
      <Route path="/about" element={<About />} />
      <Route path="*" element={<Home />} />
    </Routes>
const About = () => <div className="center"><h2>À propos</h2><p>ArenaPass Maroc est un projet étudiant de billetterie : football, basket et concerts. Les événements affichés sont des données de démonstration.</p></div>

createRoot(document.getElementById('root')).render(
  <BrowserRouter><StoreProvider>
    <Shell />

  </StoreProvider></BrowserRouter>
)
