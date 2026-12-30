import { useEffect, useState } from 'react'
import { NavLink, Outlet } from 'react-router-dom'
import { label, type Role } from './api'
import { useAuth } from './auth'
import { Button } from './ui'

const NAV: { to: string; id: string; text: string; icon: string; roles?: Role[] }[] = [
  { to: '/', id: 'dashboard', text: 'Intelligence', icon: '◧' },
  { to: '/transactions', id: 'transactions', text: 'Transactions', icon: '⇄' },
  { to: '/alerts', id: 'alerts', text: 'Fraud alerts', icon: '⚑' },
  { to: '/investigations', id: 'investigations', text: 'Investigations', icon: '⌕' },
  { to: '/accounts', id: 'accounts', text: 'Accounts', icon: '◉' },
  { to: '/rules', id: 'rules', text: 'Detection rules', icon: '⚙' },
  { to: '/users', id: 'users', text: 'Users', icon: '☺', roles: ['ADMIN'] },
  { to: '/audit', id: 'audit', text: 'Audit trail', icon: '≡', roles: ['ADMIN', 'AUDITOR'] },
]

export default function Layout() {
  const { user, logout, is } = useAuth()
  const [theme, setTheme] = useState(() => localStorage.getItem('sentinelx.theme') ?? 'dark')

  useEffect(() => {
    document.documentElement.dataset.theme = theme
    localStorage.setItem('sentinelx.theme', theme)
  }, [theme])

  return (
    <div className="flex min-h-screen flex-col md:flex-row">
      <aside className="glass flex shrink-0 flex-col gap-4 rounded-none! border-y-0 border-l-0 p-4 md:sticky md:top-0 md:h-screen md:w-60">
        <div className="flex items-center gap-2 text-lg font-bold">
          <span className="text-cyan">⛨</span> Sentinel<span className="-ml-2 text-accent">X</span>
        </div>
        <nav className="flex flex-wrap gap-1 md:flex-col">
          {NAV.filter((n) => !n.roles || is(...n.roles)).map((n) => (
            <NavLink key={n.id} to={n.to} end={n.to === '/'} data-testid={`nav-${n.id}`}
              className={({ isActive }) => `flex items-center gap-3 rounded-lg px-3 py-2 text-sm no-underline ${isActive ? 'bg-accent text-white' : 'text-muted hover:bg-surface-2'}`}>
              <span aria-hidden className="w-4 text-center">{n.icon}</span>{n.text}
            </NavLink>
          ))}
        </nav>
        <div className="mt-auto flex flex-col gap-2 text-sm">
          <div>
            <div data-testid="current-user">{user?.fullName}</div>
            <div className="text-xs text-muted" data-testid="current-role" data-value={user?.role}>{label(user?.role ?? '')}</div>
          </div>
          <Button variant="ghost" data-testid="theme-toggle" onClick={() => setTheme(theme === 'dark' ? 'light' : 'dark')}>
            {theme === 'dark' ? 'Light theme' : 'Dark theme'}
          </Button>
          <Button variant="ghost" data-testid="logout" onClick={logout}>Sign out</Button>
          <p className="m-0 text-[11px] text-muted">Simulated environment. No real money or accounts.</p>
        </div>
      </aside>
      <main className="min-w-0 flex-1 p-4 md:p-7"><Outlet /></main>
    </div>
  )
}
