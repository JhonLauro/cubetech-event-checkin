import { useState } from 'react'
import { Link, useLocation } from 'react-router-dom'
import { api } from '../../shared/api.js'
import TicketCard from './TicketCard.jsx'

// Shows a ticket passed from registration or ticket lookup.
// The ticket is never loaded by code alone: opening this URL fresh asks for code + email.
export default function TicketPage() {
  const { state } = useLocation()
  const [ticket, setTicket] = useState(state?.ticket)
  const [message, setMessage] = useState(null)
  const [cancelling, setCancelling] = useState(false)

  if (!ticket) {
    return (
      <section className="narrow">
        <Link to="/" className="back-link">← All events</Link>
        <div className="card empty-state">
          <h1>Find your ticket</h1>
          <p className="muted">For your privacy, enter your ticket code and email to see your ticket.</p>
          <Link to="/tickets/find" className="button button--primary">Find my ticket</Link>
        </div>
      </section>
    )
  }

  const canCancel = state?.contact && (ticket.status === 'CONFIRMED' || ticket.status === 'WAITLISTED')

  async function handleCancel() {
    if (!window.confirm('Cancel your registration? This frees your spot and cannot be undone.')) return
    setCancelling(true)
    setMessage(null)
    try {
      const updated = await api('/tickets/cancel', {
        method: 'POST',
        body: { ticketCode: ticket.ticketCode, contact: state.contact },
      })
      setTicket(updated)
      setMessage({ tone: 'success', text: 'Your registration is cancelled. Thank you for freeing the spot.' })
    } catch (error) {
      setMessage({ tone: 'error', text: error.message })
    } finally {
      setCancelling(false)
    }
  }

  return (
    <section className="narrow">
      <Link to="/" className="back-link">← All events</Link>
      {state?.justRegistered && ticket.status === 'CONFIRMED' && (
        <p className="alert alert--success" role="status">
          You're registered! Screenshot this QR code or save your ticket code — you'll need it at the door or to find your ticket again later.
        </p>
      )}
      {message && <p className={`alert alert--${message.tone}`} role="status">{message.text}</p>}

      <TicketCard ticket={ticket} />

      {canCancel && (
        <button type="button" className="button button--danger button--block" style={{ marginTop: 16 }}
          onClick={handleCancel} disabled={cancelling}>
          {cancelling ? 'Cancelling…' : 'Cancel my registration'}
        </button>
      )}
    </section>
  )
}
