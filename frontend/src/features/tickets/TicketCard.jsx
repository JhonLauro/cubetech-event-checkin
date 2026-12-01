import { useState } from 'react'
import QRCode from 'qrcode'
import QrCode from './QrCode.jsx'

// The ticket as shown at the door. Only Confirmed and Checked-in tickets show a QR code:
// waitlisted and cancelled tickets get a clear status instead, so they can't be used at the door.
export default function TicketCard({ ticket }) {
  const hasQr = ticket.status === 'CONFIRMED' || ticket.status === 'CHECKED_IN'
  const [copied, setCopied] = useState(false)
  const [downloading, setDownloading] = useState(false)

  async function handleCopy() {
    try {
      await navigator.clipboard?.writeText(ticket.ticketCode)
      setCopied(true)
      setTimeout(() => setCopied(false), 1800)
    } catch {
      // Clipboard unavailable on insecure contexts; user can still read/select code.
    }
  }

  async function handleDownloadQr() {
    setDownloading(true)
    try {
      const url = await QRCode.toDataURL(ticket.ticketCode, { width: 600, margin: 3, errorCorrectionLevel: 'M' })
      const a = document.createElement('a')
      a.href = url
      a.download = `GatePass-${ticket.ticketCode}.png`
      a.click()
    } finally {
      setDownloading(false)
    }
  }

  return (
    <article className="ticket ticket--animate" aria-label="Your ticket">
      <div className="ticket__head">
        <p className="ticket__eyebrow">GatePass · Official Ticket</p>
        <p className="ticket__event">{ticket.eventTitle}</p>
        <p className="ticket__sub">{ticket.dateLabel} · {ticket.timeLabel}</p>
      </div>

      <div className="ticket__body">
        {hasQr && (
          <div className="ticket__qr">
            <div className="ticket__qr-box">
              <QrCode value={ticket.ticketCode} />
            </div>
          </div>
        )}
        {ticket.status === 'CHECKED_IN' && <p style={{ margin: '10px 0 0' }}><span className="pill pill--green">Checked in</span></p>}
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
        <div className="ticket__code-row">
          <p className="ticket__code">{ticket.ticketCode}</p>
          <button type="button" className="button button--secondary button--small no-print" onClick={handleCopy}>
            {copied ? 'Copied ✓' : 'Copy'}
          </button>
        </div>

        <div className="ticket__actions no-print">
          {hasQr && (
            <button type="button" className="button button--secondary button--small" onClick={handleDownloadQr} disabled={downloading}>
              {downloading ? 'Saving…' : 'Download QR'}
            </button>
          )}
          <button type="button" className="button button--secondary button--small" onClick={() => window.print()}>
            Print ticket
          </button>
        </div>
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
