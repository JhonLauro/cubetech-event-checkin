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
          <Link to="/" className="brand">
            <img src="/logo.svg" alt="" className="brand__logo" width="30" height="30" aria-hidden="true" />
            <span>Gate<span className="brand__accent">Pass</span></span>
          </Link>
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
