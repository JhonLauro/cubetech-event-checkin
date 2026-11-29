import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from './authContext.js'

// Staff-only pages. Signed-out visitors are sent to the sign-in page, then brought back.
// (The API also refuses staff data to signed-out users, so this is not the only check.)
export default function RequireStaff() {
  const { staff, loading } = useAuth()
  const location = useLocation()

  if (loading) return <p className="muted">Checking sign-in…</p>
  if (!staff) {
    const next = encodeURIComponent(location.pathname + location.search)
    return <Navigate to={`/staff/login?next=${next}`} replace />
  }
  return <Outlet />
}
