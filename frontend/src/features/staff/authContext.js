import { createContext, useContext } from 'react'

// { staff, loading, signIn(username, password), signOut() }
export const AuthContext = createContext(null)

export function useAuth() {
  return useContext(AuthContext)
}
