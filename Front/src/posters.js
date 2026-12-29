// Custom event posters served from public/img/events/
// Match by normalized event title first so posters work regardless of MySQL auto-increment IDs.
const byTitle = {
  'maroc vs france': '/img/events/1.jpg',
  'maroc vs espagne': '/img/events/2.jpg',
  'maroc vs portugal': '/img/events/3.jpg',
  'as salé vs fus rabat': '/img/events/6.jpg',
  'as sale vs fus rabat': '/img/events/6.jpg',
  'elgrandetoto': '/img/events/11.jpg',
  'el grande toto': '/img/events/11.jpg',
  'allemagne vs japon': '/img/events/17.jpg',
}

export const eventPosters = {
  1: '/img/events/1.jpg',
  2: '/img/events/2.jpg',
  3: '/img/events/3.jpg',
  6: '/img/events/6.jpg',
  11: '/img/events/11.jpg',
  17: '/img/events/17.jpg',
}

const normalize = s => (s || '')
  .normalize('NFD')
  .replace(/[\u0300-\u036f]/g, '')
  .toLowerCase()
  .trim()

export function getEventPoster(e) {
  if (!e) return null
  const key = normalize(e.title)
  return byTitle[key] || eventPosters[e.id] || null
}
