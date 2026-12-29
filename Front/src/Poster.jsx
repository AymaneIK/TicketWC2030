import useWiki from './useWiki'
import { getEventPoster } from './posters'

const flag = code => `https://flagcdn.com/w320/${code}.png`
const colors = ['#7a0c1e', '#0a5c3e', '#3b1c6b', '#0d3b66', '#8a3b0a']

const wikiNames = { ma: 'Morocco', fr: 'France', es: 'Spain', pt: 'Portugal', br: 'Brazil', ar: 'Argentina', sn: 'Senegal', ml: 'Mali', de: 'Germany', jp: 'Japan', eg: 'Egypt', ng: 'Nigeria', it: 'Italy', nl: 'Netherlands', be: 'Belgium', hr: 'Croatia', 'gb-eng': 'England' }
function Crest({ team }) {
  const logo = useWiki([`en:${wikiNames[team.flag]} national football team`])
  return <img className={logo ? 'crest' : ''} src={logo || flag(team.flag)} alt={team.name} />
}

export default function Poster({ e }) {
  const background = `linear-gradient(135deg, ${colors[e.id % 5]}, #17040a)`
  const found = useWiki(e.wiki)
  const photo = e.photo || getEventPoster(e) || found
  if (photo) return <div className="poster photo-poster"><img className="blur" src={photo} alt="" /><img className="full" src={photo} alt={e.title} /></div>
  const sides = e.title.split(' vs ')
  return <div className="poster" style={{ background }}>
    {e.teams ? <><Crest team={e.teams[0]} /><span>VS</span><Crest team={e.teams[1]} /></>
      : sides[1] ? <span>🏀 {sides[0]}<br />vs<br />{sides[1]}</span>
        : <span>{e.category === 'concert' ? '🎤' : '🏆'}<br />{e.title}</span>}
  </div>
}
