const rates = { MAD: 1, EUR: 0.093, USD: 0.108 } // taux de démo, approximatifs
export const getPref = (key, def) => localStorage.getItem(key) || def
export function money(mad) {
  const c = getPref('currency', 'MAD')
  return `${c === 'MAD' ? Math.round(mad) : (mad * rates[c]).toFixed(2)} ${c}`
}
const words = {
  'Événements': ['Events', 'الفعاليات'], 'Revente': ['Resale', 'إعادة البيع'], 'À propos': ['About', 'حول'],
  'Réserver': ['Book', 'احجز'], 'Préférences': ['Preferences', 'التفضيلات'], 'Langue': ['Language', 'اللغة'],
  'Devise': ['Currency', 'العملة'], 'Appliquer': ['Apply', 'تطبيق'], 'À partir de': ['From', 'ابتداءً من'],
  'Contact': ['Contact', 'اتصل بنا'], 'Siège': ['Head office', 'المقر'], 'Réseaux sociaux': ['Social media', 'وسائل التواصل'],
  'Nos partenaires': ['Our partners', 'شركاؤنا'],
}
export const t = w => { const l = getPref('lang', 'fr'); return l === 'fr' ? w : words[w]?.[l === 'en' ? 0 : 1] || w }
