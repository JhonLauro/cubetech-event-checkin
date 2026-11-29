import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api } from '../../shared/api.js'
import TextField from '../../shared/TextField.jsx'

const BLANK = { title: '', description: '', venue: '', date: '', startTime: '', endTime: '', capacity: '', status: 'DRAFT' }

// Organizer form to create or edit an event. The server checks every rule again
// (end after start, capacity at least 1 and not below the number already registered).
export default function EventFormPage() {
  const { eventId } = useParams()
  const editing = Boolean(eventId)
  const navigate = useNavigate()
  const [form, setForm] = useState(BLANK)
  const [errors, setErrors] = useState({})
  const [message, setMessage] = useState(null)
  const [saving, setSaving] = useState(false)
  const [loading, setLoading] = useState(editing)
  const [registered, setRegistered] = useState(0)

  useEffect(() => {
    if (!editing) return
    api(`/staff/events/${eventId}`)
      .then((e) => {
        setForm({ title: e.title, description: e.description, venue: e.venue, date: e.date,
          startTime: e.startTime, endTime: e.endTime, capacity: String(e.capacity), status: e.status })
        setRegistered(e.registered)
      })
      .catch((err) => setMessage(err.message))
      .finally(() => setLoading(false))
  }, [editing, eventId])

  const update = (field) => (e) => {
    setForm({ ...form, [field]: e.target.value })
    if (errors[field]) setErrors({ ...errors, [field]: undefined })
  }

  function check() {
    const found = {}
    if (!form.title.trim()) found.title = 'Enter a title.'
    if (!form.venue.trim()) found.venue = 'Enter a venue.'
    if (!form.date) found.date = 'Choose a date.'
    if (!form.startTime) found.startTime = 'Choose a start time.'
    if (!form.endTime) found.endTime = 'Choose an end time.'
    else if (form.startTime && form.endTime <= form.startTime) found.endTime = 'End time must be after the start time.'
    const capacity = Number(form.capacity)
    if (!Number.isInteger(capacity) || capacity < 1) found.capacity = 'Capacity must be at least 1.'
    else if (capacity < registered) found.capacity = `${registered} people are already registered, so capacity cannot be lower than ${registered}.`
    return found
  }

  async function handleSubmit(e) {
    e.preventDefault()
    setMessage(null)
    const found = check()
    setErrors(found)
    if (Object.keys(found).length > 0) return
    setSaving(true)
    try {
      const body = { ...form, capacity: Number(form.capacity) }
      await api(editing ? `/staff/events/${eventId}` : '/staff/events', { method: editing ? 'PUT' : 'POST', body })
      navigate('/staff', { replace: true })
    } catch (err) {
      setErrors(err.fieldErrors || {})
      setMessage(err.message)
      setSaving(false)
    }
  }

  if (loading) return <p className="muted">Loading event…</p>

  return (
    <section className="narrow">
      <Link to="/staff" className="back-link">← Dashboard</Link>
      <h1>{editing ? 'Edit event' : 'New event'}</h1>
      {message && <p className="alert alert--error" role="alert">{message}</p>}

      <form onSubmit={handleSubmit} noValidate className="form card">
        <TextField id="title" label="Title" value={form.title} onChange={update('title')} error={errors.title} />
        <div className={`field${errors.description ? ' field--error' : ''}`}>
          <label htmlFor="description">Description</label>
          <textarea id="description" value={form.description} onChange={update('description')} />
        </div>
        <TextField id="venue" label="Venue" value={form.venue} onChange={update('venue')} error={errors.venue} />
        <TextField id="date" label="Date (Cebu time)" type="date" value={form.date} onChange={update('date')} error={errors.date} />
        <div className="form-row">
          <TextField id="startTime" label="Start time" type="time" value={form.startTime} onChange={update('startTime')} error={errors.startTime} />
          <TextField id="endTime" label="End time" type="time" value={form.endTime} onChange={update('endTime')} error={errors.endTime} />
        </div>
        <div className="form-row">
          <TextField id="capacity" label="Capacity" type="number" min="1" inputMode="numeric" value={form.capacity}
            onChange={update('capacity')} error={errors.capacity}
            hint={editing && registered > 0 ? `${registered} already registered` : undefined} />
          <div className={`field${errors.status ? ' field--error' : ''}`}>
            <label htmlFor="status">Status</label>
            <select id="status" value={form.status} onChange={update('status')}>
              <option value="DRAFT">Draft (hidden from attendees)</option>
              <option value="PUBLISHED">Published (open to attendees)</option>
              <option value="CLOSED">Closed (no new registrations)</option>
            </select>
          </div>
        </div>
        <button type="submit" className="button button--primary button--block" disabled={saving}>
          {saving ? 'Saving…' : editing ? 'Save changes' : 'Create event'}
        </button>
      </form>
    </section>
  )
}
