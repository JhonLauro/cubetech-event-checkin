import { spotsText } from './eventText.js'

// Shows an event's availability as text plus colour (never colour alone).
const LABELS = {
  OPEN: null, // open events show spots left instead
  FULL: 'Full',
  ENDED: 'Ended',
  CLOSED: 'Registration closed',
}

export default function AvailabilityBadge({ event }) {
  const label = LABELS[event.availability]
  if (!label) {
    return <span className="badge badge--open">{spotsText(event)}</span>
  }
  return <span className={`badge badge--${event.availability.toLowerCase()}`}>{label}</span>
}
