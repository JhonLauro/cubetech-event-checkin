const MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec']
const DAYS = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat']

// Month, day, and weekday read straight from the Cebu-time ISO string (e.g. 2026-11-24T09:00+08:00),
// so the tile shows Cebu's date whatever time zone the phone is in.
export default function DateTile({ iso }) {
  const year = Number(iso.slice(0, 4))
  const monthIdx = Number(iso.slice(5, 7)) - 1
  const day = Number(iso.slice(8, 10))
  const weekday = DAYS[new Date(Date.UTC(year, monthIdx, day)).getUTCDay()]

  return (
    <div className="date-tile" aria-hidden="true">
      <span className="date-tile__month">{MONTHS[monthIdx]}</span>
      <span className="date-tile__day">{day}</span>
      <span className="date-tile__weekday">{weekday}</span>
    </div>
  )
}
