import { useEffect, useState } from 'react'

// Essaie chaque page "langue:Titre" et renvoie la photo originale (haute résolution)
export default function useWiki(pages = []) {
  const [src, setSrc] = useState()
  const key = pages.join('|')
  useEffect(() => {
    let live = true
    setSrc(undefined)
    ;(async () => {
      for (const page of pages) {
        const [lang, title] = page.split(':')
        const data = await fetch(`https://${lang}.wikipedia.org/api/rest_v1/page/summary/${encodeURIComponent(title)}`).then(r => r.ok ? r.json() : null).catch(() => null)
        const url = data?.originalimage?.source
        if (url) { if (live) setSrc(url); return }
      }
    })()
    return () => { live = false }
  }, [key])
  return src
}
