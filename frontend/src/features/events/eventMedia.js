export function eventThumbnail(title = '') {
  const t = title.toLowerCase()
  if (t.includes('meetup') || t.includes('dev')) return '/events/cdm.jpg'
  if (t.includes('startup') || t.includes('night')) return '/events/csn.jpg'
  if (t.includes('cloud') || t.includes('summit')) return '/events/ccs.jpg'
  return '/events/default.jpg'
}
