import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { api } from '../../shared/api.js'
import TextField from '../../shared/TextField.jsx'

// Find a ticket again with ticket code + the email or mobile used to register.
export default function FindTicketPage() {
  const navigate = useNavigate()
  const [form, setForm] = useState({ ticketCode: '', contact: '' })
  const [errors, setErrors] = useState({})
  const [message, setMessage] = useState(null)
  const [searching, setSearching] = useState(false)

  const update = (field) => (e) => {
    setForm({ ...form, [field]: e.target.value })
    if (errors[field]) setErrors({ ...errors, [field]: undefined })
  }

  async function handleSubmit(e) {
    e.preventDefault()
    setMessage(null)
    const clientErrors = {}
    if (!form.ticketCode.trim()) clientErrors.ticketCode = 'Enter your ticket code.'
    if (!form.contact.trim()) clientErrors.contact = 'Enter the email or mobile number you registered with.'
    setErrors(clientErrors)
    if (Object.keys(clientErrors).length > 0) return

    setSearching(true)
    try {
      const ticket = await api('/tickets/lookup', {
        method: 'POST',
        body: { ticketCode: form.ticketCode.trim(), contact: form.contact.trim() },
      })
      navigate(`/tickets/${ticket.ticketCode}`, { state: { ticket, contact: form.contact.trim() } })
    } catch (error) {
      setErrors(error.fieldErrors || {})
      setMessage(error.message)
      setSearching(false)
    }
  }

  return (
    <section className="narrow">
      <Link to="/" className="back-link">← All events</Link>
      <div className="card">
        <p className="eyebrow">Ticket lookup</p>
        <h1>Find my ticket</h1>
        <p className="muted">Enter your ticket code and the email or mobile number you registered with.</p>

        {message && <p className="alert alert--error" role="alert">{message}</p>}

        <form onSubmit={handleSubmit} noValidate className="form">
          <TextField id="ticketCode" label="Ticket code" placeholder="CDM-7K3P9QX2MA"
            autoCapitalize="characters" autoComplete="off" spellCheck={false}
            value={form.ticketCode} onChange={update('ticketCode')} error={errors.ticketCode} />
          <TextField id="contact" label="Email or mobile number" autoComplete="email"
            value={form.contact} onChange={update('contact')} error={errors.contact} />
          <button type="submit" className="button button--primary button--block" disabled={searching}>
            {searching ? 'Searching…' : 'Find ticket'}
          </button>
        </form>
      </div>
    </section>
  )
}
