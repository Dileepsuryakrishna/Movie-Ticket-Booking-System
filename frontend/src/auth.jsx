import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { api } from './api'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try { return JSON.parse(localStorage.getItem('reelhouse-user') || 'null') } catch { return null }
  })

  const saveUser = useCallback((next) => {
    setUser(next)
    if (next) localStorage.setItem('reelhouse-user', JSON.stringify(next))
    else localStorage.removeItem('reelhouse-user')
  }, [])

  const refreshUser = useCallback(async () => {
    const { data } = await api.get('/api/users/me')
    saveUser(data?.user || data)
  }, [saveUser])

  useEffect(() => {
    if (localStorage.getItem('reelhouse-token')) refreshUser().catch(() => {})
  }, [refreshUser])

  useEffect(() => {
    const expireSession = () => setUser(null)
    window.addEventListener('auth:expired', expireSession)
    return () => window.removeEventListener('auth:expired', expireSession)
  }, [])

  const signOut = useCallback(() => {
    localStorage.removeItem('reelhouse-token')
    saveUser(null)
  }, [saveUser])

  const value = useMemo(() => ({ user, saveUser, refreshUser, signOut }), [user, saveUser, refreshUser, signOut])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  return useContext(AuthContext)
}
