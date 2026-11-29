const MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec']

// Month and day read straight from the Cebu-time ISO string (e.g. 2026-11-24T09:00+08:00),
// so the tile shows Cebu's date whatever time zone the phone is in.
export default function DateTile({ iso }) {
  const month = MONTHS[Number(iso.slice(5, 7)) - 1]
  const day = Number(iso.slice(8, 10))
  return (
    <div className="date-tile" aria-hidden="true">
      <span className="date-tile__month">{month}</span>
      <span className="date-tile__day">{day}</span>
    </div>
  )
}
