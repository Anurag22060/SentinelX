import { StrictMode, type ReactNode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import type { Role } from './api'
import { AuthProvider, useAuth } from './auth'
import './index.css'
import Layout from './Layout'
import { AccountDetail, Accounts } from './pages/Accounts'
import { Audit, Rules, Users } from './pages/Admin'
import Dashboard from './pages/Dashboard'
import { Alerts, InvestigationDetail, Investigations } from './pages/Investigations'
import Login from './pages/Login'
import Transactions from './pages/Transactions'
import { ToastProvider } from './ui'

function Guard({ roles, children }: { roles?: Role[]; children: ReactNode }) {
  const { user, loading, is } = useAuth()
  if (loading) return <p className="p-8 text-muted">Loading…</p>
  if (!user) return <Navigate to="/login" replace />
  if (roles && !is(...roles)) {
    return <p className="p-8" data-testid="access-denied">Access denied. Your role cannot open this page.</p>
  }
  return children
}

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <BrowserRouter>
      <AuthProvider>
        <ToastProvider>
          <Routes>
            <Route path="/login" element={<Login />} />
            <Route element={<Guard><Layout /></Guard>}>
              <Route index element={<Dashboard />} />
              <Route path="transactions" element={<Transactions />} />
              <Route path="alerts" element={<Alerts />} />
              <Route path="investigations" element={<Investigations />} />
              <Route path="investigations/:reference" element={<InvestigationDetail />} />
              <Route path="accounts" element={<Accounts />} />
              <Route path="accounts/:number" element={<AccountDetail />} />
              <Route path="rules" element={<Rules />} />
              <Route path="users" element={<Guard roles={['ADMIN']}><Users /></Guard>} />
              <Route path="audit" element={<Guard roles={['ADMIN', 'AUDITOR']}><Audit /></Guard>} />
              <Route path="*" element={<Navigate to="/" replace />} />
            </Route>
          </Routes>
        </ToastProvider>
      </AuthProvider>
    </BrowserRouter>
  </StrictMode>,
)
