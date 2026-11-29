import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../features/staff/authContext.js'

export default function Layout() {
  const { staff, signOut } = useAuth()
  const navigate = useNavigate()

  async function handleSignOut() {
    await signOut()
    navigate('/staff/login', { replace: true })
  }

  return (
    <>
      <header className="site-header">
        <div className="container site-header__inner">
          <Link to="/" className="brand"><span className="brand__mark" aria-hidden="true">C</span>Cebu Events</Link>
          <nav className="site-nav" aria-label="Main">
            {staff ? (
              <>
                <NavLink to="/staff" end>Staff</NavLink>
                <button type="button" className="link-button" onClick={handleSignOut}>Sign out</button>
              </>
            ) : (
              <NavLink to="/tickets/find">Find my ticket</NavLink>
            )}
          </nav>
        </div>
      </header>
      <main className="container page">
        <Outlet />
      </main>
      <footer className="container site-footer">
        <span>All times are Cebu time (UTC+8).</span>
        {!staff && <Link to="/staff/login">Staff sign-in</Link>}
      </footer>
    </>
  )
}
