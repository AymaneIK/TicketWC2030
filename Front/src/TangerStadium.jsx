import { useEffect, useRef, useState } from 'react'
import { t } from './i18n'

// La page 3D de l'équipe (public/stadium/tanger.html) envoie les sièges choisis par postMessage
export default function TangerStadium({ taken, onChange }) {
  const frame = useRef()
  const [ready, setReady] = useState(false)
  useEffect(() => {
    const listen = e => {
      if (e.origin !== location.origin || e.source !== frame.current?.contentWindow) return
      if (e.data.type === 'ready') setReady(true)
      if (e.data.type === 'seats') onChange(e.data.seats)
    }
    addEventListener('message', listen)
    return () => removeEventListener('message', listen)
  }, [])
  useEffect(() => {
    if (ready) frame.current.contentWindow.postMessage({ type: 'taken', taken }, location.origin)
  }, [ready, taken])
  return <div className="stadium3d">
    {!ready && <p>{t('Chargement du stade en 3D…')}</p>}
    <iframe ref={frame} src="/stadium/tanger.html" title={t('Grand Stade de Tanger en 3D')} allowFullScreen />
    <button className="ghost" onClick={() => frame.current.requestFullscreen()}>{t('Plein écran')}</button>
  </div>
}
