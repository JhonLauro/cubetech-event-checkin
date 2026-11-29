import { useCallback, useEffect, useMemo, useState } from 'react'
import { api } from '../../shared/api.js'
import { AuthContext } from './authContext.js'

// Knows which staff member is signed in (asks the server once on load).
// The server is the real gatekeeper; this only decides what the screens show.
export default function AuthProvider({ children }) {
  const [staff, setStaff] = useState(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    api('/auth/me')
      .then(setStaff)
      .catch(() => setStaff(null))
      .finally(() => setLoading(false))
  }, [])

  const signIn = useCallback(async (username, password) => {
    const me = await api('/auth/login', { method: 'POST', form: { username, password } })
    setStaff(me)
    return me
  }, [])

  const signOut = useCallback(async () => {
    try {
      await api('/auth/logout', { method: 'POST' })
    } finally {
      setStaff(null)
    }
  }, [])

  const value = useMemo(() => ({ staff, loading, signIn, signOut }), [staff, loading, signIn, signOut])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
