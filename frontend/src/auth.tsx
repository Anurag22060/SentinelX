import { createContext, useContext, useEffect, useState, type ReactNode } from 'react'
import { http, token, type Role, type User } from './api'

interface Auth {
  user: User | null
  loading: boolean
  login: (username: string, password: string) => Promise<void>
  loginWithGoogle: (credential: string) => Promise<void>
  logout: () => void
  /** UI convenience only; the API enforces the same rules. */
  is: (...roles: Role[]) => boolean
}

const Context = createContext<Auth>(null!)
export const useAuth = () => useContext(Context)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [loading, setLoading] = useState(!!token.get())

  useEffect(() => {
    if (!token.get()) return
    http.get<User>('/auth/me').then((r) => setUser(r.data)).catch(() => token.clear()).finally(() => setLoading(false))
  }, [])

  const value: Auth = {
    user,
    loading,
    login: async (username, password) => {
      const { data } = await http.post('/auth/login', { username, password })
      token.set(data.token)
      setUser(data.user)
    },
    loginWithGoogle: async (credential) => {
      const { data } = await http.post('/auth/google', { credential })
      token.set(data.token)
      setUser(data.user)
    },
    logout: () => {
      token.clear()
      setUser(null)
    },
    is: (...roles) => !!user && roles.includes(user.role),
  }
  return <Context.Provider value={value}>{children}</Context.Provider>
}
