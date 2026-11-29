import { useCallback, useEffect, useState } from 'react'
import { api } from './api.js'

/**
 * Loads data from the API for a page.
 * Returns { data, error, loading, reload }. Reloads when `path` changes or `reload()` is called.
 * A reload keeps the current data on screen until the new data arrives (no flicker).
 */
export function useApi(path) {
  const [state, setState] = useState({ data: null, error: null, loading: true })
  const [nonce, setNonce] = useState(0)

  useEffect(() => {
    let active = true
    setState((prev) => ({ ...prev, loading: prev.data === null }))
    api(path)
      .then((data) => active && setState({ data, error: null, loading: false }))
      .catch((error) => active && setState({ data: null, error, loading: false }))
    return () => {
      active = false
    }
  }, [path, nonce])

  const reload = useCallback(() => setNonce((n) => n + 1), [])
  return { ...state, reload }
}
