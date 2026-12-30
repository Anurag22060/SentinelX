import { createContext, useCallback, useContext, useEffect, useState, type ReactNode, type ButtonHTMLAttributes } from 'react'
import { errorMessage, http, label, type Page, type RiskLevel } from './api'

/** GET with reload support. Keeps the previous data while refetching and ignores stale responses. */
export function useGet<T>(url: string, params?: Record<string, unknown>) {
  const [data, setData] = useState<T | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(true)
  const [version, setVersion] = useState(0)
  const key = JSON.stringify(params ?? {})

  useEffect(() => {
    const abort = new AbortController()
    setLoading(true)
    const clean = Object.fromEntries(Object.entries(JSON.parse(key)).filter(([, v]) => v !== '' && v != null))
    http.get<T>(url, { params: clean, signal: abort.signal })
      .then((r) => { setData(r.data); setError(null); setLoading(false) })
      .catch((e) => { if (!abort.signal.aborted) { setError(errorMessage(e)); setLoading(false) } })
    return () => abort.abort()
  }, [url, key, version])

  const reload = useCallback(() => setVersion((v) => v + 1), [])
  return { data, error, loading, reload, setData }
}

type Toast = { message: string; kind: 'success' | 'error' } | null
const ToastContext = createContext<(t: NonNullable<Toast>) => void>(() => {})

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toast, setToast] = useState<Toast>(null)
  useEffect(() => {
    if (!toast) return
    const timer = setTimeout(() => setToast(null), 5000)
    return () => clearTimeout(timer)
  }, [toast])
  return (
    <ToastContext.Provider value={setToast}>
      {children}
      {toast && (
        <div role="status" data-testid="toast" data-kind={toast.kind}
          className="glass fixed right-5 bottom-5 z-50 max-w-md px-4 py-3 text-sm shadow-xl"
          style={{ borderColor: toast.kind === 'error' ? 'var(--critical)' : 'var(--good)' }}>
          {toast.kind === 'error' ? '⚠ ' : '✓ '}{toast.message}
        </div>
      )}
    </ToastContext.Provider>
  )
}

/** Runs a mutation and reports the outcome. Resolves true on success. */
export function useAction() {
  const toast = useContext(ToastContext)
  return useCallback(async (work: () => Promise<unknown>, success: string) => {
    try {
      await work()
      toast({ kind: 'success', message: success })
      return true
    } catch (error) {
      toast({ kind: 'error', message: errorMessage(error) })
      return false
    }
  }, [toast])
}

export function PageHeader({ title, subtitle, actions }: { title: string; subtitle?: string; actions?: ReactNode }) {
  return (
    <header className="mb-5 flex flex-wrap items-end justify-between gap-3">
      <div>
        <h1 className="m-0 text-2xl font-semibold" data-testid="page-title">{title}</h1>
        {subtitle && <p className="mt-1 mb-0 text-sm text-muted">{subtitle}</p>}
      </div>
      <div className="flex flex-wrap items-center gap-2">{actions}</div>
    </header>
  )
}

export function Card({ title, children, className = '', testId }:
  { title?: string; children: ReactNode; className?: string; testId?: string }) {
  return (
    <section className={`glass p-4 ${className}`} data-testid={testId}>
      {title && <h2 className="mt-0 mb-3 text-sm font-semibold tracking-wide text-muted uppercase">{title}</h2>}
      {children}
    </section>
  )
}

export function Button({ variant = 'primary', className = '', ...props }:
  ButtonHTMLAttributes<HTMLButtonElement> & { variant?: 'primary' | 'ghost' | 'danger' }) {
  const styles = {
    primary: 'bg-accent text-white border-transparent',
    ghost: 'bg-surface-2 text-ink border-line',
    danger: 'bg-transparent text-ink border-(--critical)',
  }[variant]
  return <button type="button" {...props}
    className={`cursor-pointer rounded-lg border px-3 py-1.5 text-sm font-medium disabled:cursor-not-allowed disabled:opacity-40 ${styles} ${className}`} />
}

export function Field({ label: text, children }: { label: string; children: ReactNode }) {
  return <label className="flex flex-col gap-1 text-xs text-muted">{text}{children}</label>
}

const TONE: Record<string, string> = {
  APPROVED: 'good', ACTIVE: 'good', FALSE_POSITIVE: 'good', LOW: 'good',
  FLAGGED: 'warning', OPEN: 'warning', MEDIUM: 'warning', INVESTIGATING: 'warning', UNDER_INVESTIGATION: 'warning',
  HIGH: 'serious', FROZEN: 'serious', FAILED: 'serious',
  BLOCKED: 'critical', REJECTED: 'critical', CRITICAL: 'critical', CONFIRMED_FRAUD: 'critical',
}

export function Badge({ value, testId }: { value: string; testId?: string }) {
  const color = TONE[value] ? `var(--${TONE[value]})` : 'var(--muted)'
  return (
    <span data-testid={testId} data-value={value}
      className="inline-flex items-center gap-1.5 rounded-full border border-line bg-surface-2 px-2 py-0.5 text-xs font-medium whitespace-nowrap">
      <span className="h-2 w-2 rounded-full" style={{ background: color }} />
      {label(value)}
    </span>
  )
}

export function RiskMeter({ score, level }: { score: number; level: RiskLevel }) {
  return (
    <span className="inline-flex items-center gap-2 whitespace-nowrap" title={`${level} risk`}>
      <span className="h-1.5 w-16 overflow-hidden rounded-full bg-surface-2">
        <span className={`meter-fill block h-full rounded-full ${level === 'CRITICAL' ? 'pulse-dot' : ''}`}
          style={{ width: `${score}%`, background: `var(--${TONE[level]})` }} />
      </span>
      <span className="text-xs tabular-nums">{score} <span className="text-muted">{level}</span></span>
    </span>
  )
}

export interface Column<T> { header: string; cell: (row: T) => ReactNode; className?: string }

export function Table<T>({ id, rows, columns, rowKey, onRow, loading, error }: {
  id: string; rows: T[] | undefined; columns: Column<T>[]; rowKey: (row: T) => string
  onRow?: (row: T) => void; loading?: boolean; error?: string | null
}) {
  return (
    <div className="overflow-x-auto" data-testid={`${id}-table`} data-loading={!!loading}>
      <table className="w-full border-collapse text-sm">
        <thead>
          <tr>{columns.map((c) => <th key={c.header} className="border-b border-line px-3 py-2 text-left text-xs font-medium text-muted uppercase">{c.header}</th>)}</tr>
        </thead>
        <tbody>
          {rows?.map((row) => (
            <tr key={rowKey(row)} data-testid={`${id}-row`} data-ref={rowKey(row)} onClick={onRow && (() => onRow(row))}
              className={`border-b border-line/60 ${onRow ? 'cursor-pointer hover:bg-surface-2' : ''}`}>
              {columns.map((c) => <td key={c.header} className={`px-3 py-2 ${c.className ?? ''}`}>{c.cell(row)}</td>)}
            </tr>
          ))}
        </tbody>
      </table>
      {error && <p className="p-4 text-sm" data-testid="load-error">⚠ {error}</p>}
      {!error && !loading && rows?.length === 0 && <p className="p-4 text-center text-sm text-muted" data-testid={`${id}-empty`}>No records match.</p>}
      {loading && !rows && <p className="p-4 text-center text-sm text-muted">Loading…</p>}
    </div>
  )
}

export function Pager<T>({ page, onPage }: { page: Page<T> | null; onPage: (n: number) => void }) {
  if (!page) return null
  return (
    <div className="mt-3 flex items-center justify-end gap-2 text-sm text-muted">
      <span data-testid="pagination-info">{page.totalElements} results · page {page.page + 1} of {Math.max(page.totalPages, 1)}</span>
      <Button variant="ghost" data-testid="pagination-prev" disabled={page.page === 0} onClick={() => onPage(page.page - 1)}>Previous</Button>
      <Button variant="ghost" data-testid="pagination-next" disabled={page.page + 1 >= page.totalPages} onClick={() => onPage(page.page + 1)}>Next</Button>
    </div>
  )
}

export function Modal({ title, onClose, children, testId }:
  { title: string; onClose: () => void; children: ReactNode; testId: string }) {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => e.key === 'Escape' && onClose()
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose])
  return (
    <div className="fixed inset-0 z-40 flex items-start justify-center overflow-y-auto bg-black/60 p-4">
      <div role="dialog" aria-modal="true" aria-label={title} data-testid={testId}
        className="my-8 w-full max-w-2xl rounded-2xl border border-line bg-surface p-5 shadow-2xl">
        <div className="mb-4 flex items-center justify-between">
          <h2 className="m-0 text-lg font-semibold">{title}</h2>
          <Button variant="ghost" data-testid="modal-close" onClick={onClose}>Close</Button>
        </div>
        {children}
      </div>
    </div>
  )
}

export function Facts({ items }: { items: [string, ReactNode][] }) {
  return (
    <dl className="m-0 grid grid-cols-2 gap-3 sm:grid-cols-3">
      {items.map(([k, v]) => <div key={k}><dt className="text-xs text-muted">{k}</dt><dd className="m-0 text-sm break-words">{v}</dd></div>)}
    </dl>
  )
}
