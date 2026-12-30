import { useState } from 'react'
import { Area, AreaChart, CartesianGrid, Legend, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { label, money, when, type Audit } from '../api'
import { Card, Field, PageHeader, useGet, Button } from '../ui'

interface Summary {
  totalTransactions: number; totalValue: number; suspiciousTransactions: number; blockedTransactions: number
  highRiskAccounts: number; pendingInvestigations: number; openAlerts: number
}
interface Trend { date: string; total: number; suspicious: number; blocked: number; value: number }

const day = (offset: number) => new Date(Date.now() - offset * 86_400_000).toISOString().slice(0, 10)
const LEVELS = [['LOW', 'good', '0–29'], ['MEDIUM', 'warning', '30–59'], ['HIGH', 'serious', '60–79'], ['CRITICAL', 'critical', '80–100']]
const axis = { stroke: 'var(--muted)', fontSize: 11, tickLine: false, axisLine: false }
const tooltip = { contentStyle: { background: 'var(--surface)', border: '1px solid var(--line)', borderRadius: 8, fontSize: 12 }, itemStyle: { color: 'var(--ink)' } }

function Stat({ id, title, value, hint }: { id: string; title: string; value?: string | number; hint?: string }) {
  return (
    <Card>
      <div className="text-xs text-muted">{title}</div>
      <div className="mt-1 text-2xl font-semibold" data-testid={id}>{value ?? '—'}</div>
      {hint && <div className="mt-1 text-xs text-muted">{hint}</div>}
    </Card>
  )
}

export default function Dashboard() {
  const [range, setRange] = useState({ from: day(29), to: day(0) })
  const summary = useGet<Summary>('/analytics/summary', range)
  const trends = useGet<Trend[]>('/analytics/trends', range)
  const risk = useGet<{ levels: Record<string, number> }>('/analytics/risk-distribution', range)
  const events = useGet<Audit[]>('/analytics/security-events')
  const s = summary.data
  const maxLevel = Math.max(1, ...Object.values(risk.data?.levels ?? {}))
  const points = trends.data?.map((t) => ({ ...t, label: t.date.slice(5) })) ?? []

  return (
    <>
      <PageHeader title="Intelligence dashboard" subtitle="Portfolio-wide fraud and risk posture (dates in UTC)"
        actions={<>
          {[7, 30, 90].map((n) => (
            <Button key={n} variant={range.from === day(n - 1) && range.to === day(0) ? 'primary' : 'ghost'}
              data-testid={`range-${n}`} onClick={() => setRange({ from: day(n - 1), to: day(0) })}>{n} days</Button>
          ))}
          <Field label="From"><input type="date" className="input" data-testid="filter-from" value={range.from} max={range.to} onChange={(e) => e.target.value && setRange({ ...range, from: e.target.value })} /></Field>
          <Field label="To"><input type="date" className="input" data-testid="filter-to" value={range.to} min={range.from} onChange={(e) => e.target.value && setRange({ ...range, to: e.target.value })} /></Field>
        </>} />
      {summary.error && <p data-testid="load-error">⚠ {summary.error}</p>}
      <div className="grid grid-cols-2 gap-3 lg:grid-cols-3 2xl:grid-cols-6">
        <Stat id="stat-total-transactions" title="Total transactions" value={s?.totalTransactions.toLocaleString()} />
        <Stat id="stat-total-value" title="Transaction value" value={s ? money(s.totalValue) : undefined} hint="Excludes refused attempts" />
        <Stat id="stat-suspicious" title="Suspicious transactions" value={s?.suspiciousTransactions} hint="Risk score 60+" />
        <Stat id="stat-blocked" title="Blocked transactions" value={s?.blockedTransactions} />
        <Stat id="stat-high-risk-accounts" title="High-risk accounts" value={s?.highRiskAccounts} hint="Current, score 60+" />
        <Stat id="stat-pending-investigations" title="Pending investigations" value={s?.pendingInvestigations} hint={s ? `${s.openAlerts} open alerts` : undefined} />
      </div>
      <div className="mt-4 grid gap-4 xl:grid-cols-2">
        <Card title="Transaction volume per day" testId="chart-volume">
          <ResponsiveContainer width="100%" height={240}>
            <AreaChart data={points}>
              <CartesianGrid stroke="var(--line)" vertical={false} />
              <XAxis dataKey="label" {...axis} minTickGap={24} /><YAxis {...axis} width={36} allowDecimals={false} />
              <Tooltip {...tooltip} />
              <Area dataKey="total" name="Transactions" type="linear" isAnimationActive={false} stroke="var(--series-1)" strokeWidth={2} fill="var(--series-1)" fillOpacity={0.15} />
            </AreaChart>
          </ResponsiveContainer>
        </Card>
        <Card title="Fraud detection trend" testId="chart-fraud">
          <ResponsiveContainer width="100%" height={240}>
            <LineChart data={points}>
              <CartesianGrid stroke="var(--line)" vertical={false} />
              <XAxis dataKey="label" {...axis} minTickGap={24} /><YAxis {...axis} width={36} allowDecimals={false} />
              <Tooltip {...tooltip} /><Legend formatter={(v) => <span style={{ color: 'var(--ink)', fontSize: 12 }}>{v}</span>} />
              <Line dataKey="suspicious" name="Suspicious" type="linear" isAnimationActive={false} stroke="var(--series-1)" strokeWidth={2} dot={false} />
              <Line dataKey="blocked" name="Blocked" type="linear" isAnimationActive={false} stroke="var(--series-2)" strokeWidth={2} strokeDasharray="5 3" dot={false} />
            </LineChart>
          </ResponsiveContainer>
        </Card>
        <Card title="Risk distribution" testId="chart-risk">
          <ul className="m-0 flex list-none flex-col gap-3 p-0">
            {LEVELS.map(([level, tone, band]) => {
              const count = risk.data?.levels[level] ?? 0
              return (
                <li key={level} className="grid grid-cols-[7.5rem_1fr_3rem] items-center gap-3 text-sm" title={`${level}: ${count} transactions`}>
                  <span>{label(level)} <span className="text-xs text-muted">{band}</span></span>
                  <span className="h-3 rounded-r bg-surface-2"><span className="meter-fill block h-full rounded-r" style={{ width: `${(count / maxLevel) * 100}%`, background: `var(--${tone})` }} /></span>
                  <span className="text-right tabular-nums" data-testid={`risk-${level}`}>{count}</span>
                </li>
              )
            })}
          </ul>
        </Card>
        <Card title="Recent security events" testId="security-events">
          <ul className="m-0 flex list-none flex-col gap-2 p-0 text-sm">
            {events.data?.map((e) => (
              <li key={e.id} data-testid="security-event" className="flex justify-between gap-3 border-b border-line/60 pb-2">
                <span><b className="font-medium">{label(e.action)}</b> <span className="text-muted">{e.entityId} · {e.actor}</span></span>
                <time className="shrink-0 text-xs text-muted">{when(e.createdAt)}</time>
              </li>
            ))}
          </ul>
        </Card>
      </div>
    </>
  )
}
