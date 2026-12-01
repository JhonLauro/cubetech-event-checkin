// One big, clear result for the door. Each result has its own heading text and icon,
// so it is readable without relying on colour.
const LOOK = {
  CHECKED_IN: { tone: 'green', icon: '✓', title: 'Checked in', motion: 'pop' },
  ALREADY_CHECKED_IN: { tone: 'yellow', icon: '!', title: 'Already checked in', motion: 'pop' },
  WAITLISTED: { tone: 'red', icon: '✕', title: 'On waitlist — not confirmed', motion: 'shake' },
  CANCELLED: { tone: 'red', icon: '✕', title: 'Cancelled', motion: 'shake' },
  INVALID: { tone: 'red', icon: '✕', title: 'Invalid ticket', motion: 'shake' },
  NOT_EVENT_DAY: { tone: 'red', icon: '✕', title: 'Not the event day', motion: 'shake' },
}

export default function CheckInResultPanel({ result }) {
  const look = LOOK[result.outcome]
  return (
    <div
      className={`checkin-result checkin-result--${look.tone} checkin-result--${look.motion}`}
      role="status"
      aria-live="assertive"
    >
      <div className="checkin-result__icon" aria-hidden="true">{look.icon}</div>
      <div>
        <p className="checkin-result__title">{look.title}</p>
        {result.attendeeName && <p className="checkin-result__name">{result.attendeeName}</p>}
        <p className="checkin-result__message">{result.message}</p>
        <p className="checkin-result__code">{result.ticketCode}</p>
      </div>
    </div>
  )
}
