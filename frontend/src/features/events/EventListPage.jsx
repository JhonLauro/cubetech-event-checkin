import { useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { useApi } from '../../shared/useApi.js'
import AvailabilityBadge from './AvailabilityBadge.jsx'
import DateTile from './DateTile.jsx'
import { eventThumbnail } from './eventMedia.js'
import { spotsText } from './eventText.js'

const FILTERS = [
  { id: 'ALL', label: 'All' },
  { id: 'OPEN', label: 'Open' },
  { id: 'FULL', label: 'Waitlist / Full' },
  { id: 'ENDED', label: 'Ended' },
]

export default function EventListPage() {
  const { data: events, error, loading } = useApi('/events')
  const [filter, setFilter] = useState('ALL')
  const [query, setQuery] = useState('')

  const counts = useMemo(() => {
    const list = events ?? []
    return {
      ALL: list.length,
      OPEN: list.filter((e) => e.availability === 'OPEN').length,
      FULL: list.filter((e) => e.availability === 'FULL').length,
      ENDED: list.filter((e) => e.availability === 'ENDED' || e.availability === 'CLOSED').length,
    }
  }, [events])

  const visible = useMemo(() => {
    const list = events ?? []
    const q = query.trim().toLowerCase()
    return list.filter((e) => {
      const matchesFilter =
        filter === 'ALL' ||
        (filter === 'ENDED'
          ? e.availability === 'ENDED' || e.availability === 'CLOSED'
          : e.availability === filter)
      if (!matchesFilter) return false
      if (!q) return true
      return e.title.toLowerCase().includes(q) || e.venue.toLowerCase().includes(q)
    })
  }, [events, filter, query])

  return (
    <section>
      <div className="page-intro">
        <div className="page-intro__dots" aria-hidden="true" />
        <h1>Upcoming events <span className="page-intro__accent">in Cebu</span></h1>
        <p>Register in a minute, get a QR ticket, and show it at the door. Free to join.</p>
      </div>

      {events && events.length > 0 && (
        <div className="card filter-bar">
          <div className="filter-pills" role="tablist" aria-label="Filter events by availability">
            {FILTERS.map((f) => (
              <button
                key={f.id}
                type="button"
                role="tab"
                aria-selected={filter === f.id}
                className={`filter-pill${filter === f.id ? ' filter-pill--active' : ''}`}
                onClick={() => setFilter(f.id)}
              >
                <span>{f.label}</span>
                <span className="filter-pill__count">{counts[f.id]}</span>
              </button>
            ))}
          </div>
          <div className="search-wrap">
            <input
              type="search"
              className="search-input"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search events or venues…"
              aria-label="Search events or venues"
            />
            {query && (
              <button type="button" className="search-clear" onClick={() => setQuery('')} aria-label="Clear search">
                ×
              </button>
            )}
          </div>
        </div>
      )}

      {loading && <p className="muted">Loading events…</p>}
      {error && <p className="alert alert--error" role="alert">Could not load events. Please try again.</p>}
      {events && events.length === 0 && <p className="muted">No events yet. Check back soon.</p>}

      {events && events.length > 0 && visible.length === 0 && (
        <div className="card empty-state">
          <p className="muted" style={{ margin: '0 0 12px' }}>No events match your filter.</p>
          <button type="button" className="button button--secondary button--small" onClick={() => { setFilter('ALL'); setQuery('') }}>
            Reset filters
          </button>
        </div>
      )}

      {visible.length > 0 && (
        <ul className="event-list">
          {visible.map((event, idx) => (
            <li key={event.id} className="fade-up" style={{ animationDelay: `${Math.min(idx * 55, 220)}ms` }}>
              <Link
                to={`/events/${event.id}`}
                className={`event-card${event.availability === 'ENDED' ? ' event-card--ended' : ''}`}
              >
                <div className="event-card__main">
                  <DateTile iso={event.startsAt} />
                  <div className="event-card__body">
                    <div className="event-card__top">
                      <h2 className="event-card__title">{event.title}</h2>
                      <AvailabilityBadge event={event} />
                    </div>
                    <p className="event-card__meta">
                      <span>{event.timeLabel} <span className="muted">(Cebu time)</span></span>
                    </p>
                    <p className="event-card__venue">{event.venue}</p>
                    <p className={`event-card__spots event-card__spots--${event.availability.toLowerCase()}`}>
                      {spotsText(event)}
                      {event.availability === 'FULL' && <span className="muted"> · Waitlist open</span>}
                    </p>
                  </div>
                </div>
                <div className="event-card__thumb-wrap">
                  <img
                    src={eventThumbnail(event.title)}
                    alt=""
                    className="event-card__thumb"
                    loading="lazy"
                  />
                </div>
              </Link>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
