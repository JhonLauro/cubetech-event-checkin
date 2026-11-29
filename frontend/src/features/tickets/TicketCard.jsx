import QrCode from './QrCode.jsx'

// The ticket as shown at the door. Only Confirmed and Checked-in tickets show a QR code:
// waitlisted and cancelled tickets get a clear status instead, so they can't be used at the door.
export default function TicketCard({ ticket }) {
  const hasQr = ticket.status === 'CONFIRMED' || ticket.status === 'CHECKED_IN'

  return (
    <article className="ticket" aria-label="Your ticket">
      <div className="ticket__head">
        <p className="ticket__event">{ticket.eventTitle}</p>
        <p className="ticket__sub">{ticket.dateLabel} · {ticket.timeLabel}</p>
      </div>

      <div className="ticket__body">
        {hasQr && (
          <div className="ticket__qr">
            <QrCode value={ticket.ticketCode} />
          </div>
        )}
        {ticket.status === 'CHECKED_IN' && <p><span className="pill pill--green">Checked in</span></p>}
        {ticket.status === 'WAITLISTED' && (
          <div className="ticket__status alert--warning">
            <strong>You are #{ticket.waitlistPosition} on the waitlist</strong>
            Not confirmed yet. If a spot opens, staff will confirm your ticket and it will show a QR code here.
          </div>
        )}
        {ticket.status === 'CANCELLED' && (
          <div className="ticket__status alert--error">
            <strong>Cancelled</strong>
            This registration was cancelled and the ticket is no longer valid.
          </div>
        )}
        <p className="ticket__code-label">Ticket code</p>
        <p className="ticket__code">{ticket.ticketCode}</p>
      </div>

      <div className="ticket__tear" aria-hidden="true" />

      <dl className="details-list details-list--plain">
        <div>
          <dt>Name</dt>
          <dd>{ticket.attendeeName}</dd>
        </div>
        <div>
          <dt>Venue</dt>
          <dd>{ticket.venue}</dd>
        </div>
      </dl>
    </article>
  )
}
