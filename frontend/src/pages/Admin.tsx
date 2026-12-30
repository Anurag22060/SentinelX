import { useState, type FormEvent } from 'react'
import { http, label, when, type Audit as AuditRow, type Page, type Rule, type User } from '../api'
import { useAuth } from '../auth'
import { Badge, Button, Card, Field, Modal, PageHeader, Pager, Table, useAction, useGet, type Column } from '../ui'

export function Rules() {
  const { is } = useAuth()
  const rules = useGet<Rule[]>('/fraud/rules')
  const settings = useGet<{ flagThreshold: number; blockThreshold: number }>('/fraud/settings')
  const devices = useGet<{ deviceId: string; reason: string; addedBy: string }[]>('/fraud/devices')
  const run = useAction()
  const [device, setDevice] = useState({ deviceId: '', reason: '' })
  const admin = is('ADMIN')
  const s = settings.data

  return (
    <>
      <PageHeader title="Detection rules" subtitle="Weights and thresholds apply to the next transaction scored" />
      {s && (
        <Card title="Decision thresholds" className="mb-4">
          <form className="flex flex-wrap items-end gap-3" onSubmit={(e) => { e.preventDefault(); run(() => http.put('/fraud/settings', s), 'Thresholds saved') }}>
            <Field label="Flag for review at score"><input className="input" type="number" min={1} max={100} disabled={!admin} data-testid="flag-threshold" value={s.flagThreshold} onChange={(e) => settings.setData({ ...s, flagThreshold: +e.target.value })} /></Field>
            <Field label="Block at score"><input className="input" type="number" min={1} max={100} disabled={!admin} data-testid="block-threshold" value={s.blockThreshold} onChange={(e) => settings.setData({ ...s, blockThreshold: +e.target.value })} /></Field>
            {admin && <Button type="submit" data-testid="settings-save">Save thresholds</Button>}
          </form>
        </Card>
      )}
      <div className="grid gap-3 lg:grid-cols-2">
        {rules.data?.map((r) => <RuleCard key={r.code} rule={r} admin={admin} onSaved={rules.reload} />)}
      </div>
      <Card title="Suspicious devices" className="mt-4">
        {is('ADMIN', 'FRAUD_ANALYST') && (
          <form className="mb-3 flex flex-wrap gap-2" onSubmit={async (e) => { e.preventDefault(); if (await run(() => http.post('/fraud/devices', device), 'Device listed')) { setDevice({ deviceId: '', reason: '' }); devices.reload() } }}>
            <input className="input" required data-testid="device-id" placeholder="Device ID" value={device.deviceId} onChange={(e) => setDevice({ ...device, deviceId: e.target.value })} />
            <input className="input flex-1" required data-testid="device-reason" placeholder="Reason" value={device.reason} onChange={(e) => setDevice({ ...device, reason: e.target.value })} />
            <Button type="submit" data-testid="device-add">Add device</Button>
          </form>
        )}
        <Table id="device" rows={devices.data ?? undefined} rowKey={(d) => d.deviceId} loading={devices.loading} columns={[
          { header: 'Device', cell: (d) => <code>{d.deviceId}</code> },
          { header: 'Reason', cell: (d) => d.reason },
          { header: 'Added by', cell: (d) => d.addedBy },
          { header: '', cell: (d) => is('ADMIN', 'FRAUD_ANALYST') && <Button variant="ghost" data-testid="device-remove" onClick={async () => { if (await run(() => http.delete(`/fraud/devices/${encodeURIComponent(d.deviceId)}`), 'Device removed')) devices.reload() }}>Remove</Button> },
        ]} />
      </Card>
    </>
  )
}

function RuleCard({ rule, admin, onSaved }: { rule: Rule; admin: boolean; onSaved: () => void }) {
  const run = useAction()
  const [r, setRule] = useState(rule)
  const save = async (e: FormEvent) => {
    e.preventDefault()
    if (await run(() => http.put(`/fraud/rules/${r.code}`, r), `${r.name} saved`)) onSaved()
  }
  return (
    <Card testId={`rule-${r.code}`}>
      <form onSubmit={save}>
        <div className="flex items-center justify-between gap-2">
          <h3 className="m-0 text-base">{r.name}</h3>
          <label className="flex items-center gap-2 text-xs"><input type="checkbox" data-testid="rule-enabled" disabled={!admin} checked={r.enabled} onChange={(e) => setRule({ ...r, enabled: e.target.checked })} />Enabled</label>
        </div>
        <p className="mt-1 text-sm text-muted">{r.description}</p>
        <div className="flex flex-wrap items-end gap-2">
          <Field label="Score weight"><input className="input w-24" data-testid="rule-weight" type="number" min={1} max={100} disabled={!admin} value={r.weight} onChange={(e) => setRule({ ...r, weight: +e.target.value })} /></Field>
          {r.threshold != null && <Field label="Threshold"><input className="input w-32" data-testid="rule-threshold" type="number" min={1} step="any" disabled={!admin} value={r.threshold} onChange={(e) => setRule({ ...r, threshold: +e.target.value })} /></Field>}
          {r.windowSeconds != null && <Field label="Window (seconds)"><input className="input w-32" data-testid="rule-window" type="number" min={1} disabled={!admin} value={r.windowSeconds} onChange={(e) => setRule({ ...r, windowSeconds: +e.target.value })} /></Field>}
          {admin && <Button type="submit" variant="ghost" data-testid="rule-save">Save</Button>}
        </div>
      </form>
    </Card>
  )
}

const ROLES = ['ADMIN', 'FRAUD_ANALYST', 'INVESTIGATOR', 'AUDITOR']

export function Users() {
  const users = useGet<User[]>('/users')
  const run = useAction()
  const [creating, setCreating] = useState(false)
  const [linking, setLinking] = useState<User | null>(null)
  const [form, setForm] = useState({ username: '', fullName: '', password: '', role: 'FRAUD_ANALYST' })
  const create = async (e: FormEvent) => {
    e.preventDefault()
    if (await run(() => http.post('/users', form), 'User created')) {
      setCreating(false)
      setForm({ username: '', fullName: '', password: '', role: 'FRAUD_ANALYST' })
      users.reload()
    }
  }
  const bind = (name: keyof typeof form) => ({
    className: 'input', 'data-testid': `user-${name}`, value: form[name], required: true,
    onChange: (e: { target: { value: string } }) => setForm({ ...form, [name]: e.target.value }),
  })
  const columns: Column<User>[] = [
    { header: 'Username', cell: (u) => u.username },
    { header: 'Name', cell: (u) => u.fullName },
    { header: 'Role', cell: (u) => label(u.role) },
    { header: 'Google sign-in', cell: (u) => (
      <Button variant="ghost" data-testid="user-link" onClick={() => setLinking(u)}>{u.email ?? 'Link email'}</Button>
    ) },
    { header: 'State', cell: (u) => <Badge value={u.enabled ? 'ACTIVE' : 'DISABLED'} /> },
    { header: '', cell: (u) => (
      <Button variant="ghost" data-testid="user-toggle" onClick={async () => {
        if (await run(() => http.put(`/users/${u.id}`, { fullName: u.fullName, role: u.role, enabled: !u.enabled }), u.enabled ? 'User disabled' : 'User enabled')) users.reload()
      }}>{u.enabled ? 'Disable' : 'Enable'}</Button>
    ) },
  ]
  return (
    <>
      <PageHeader title="Users and roles" actions={<Button data-testid="new-user" onClick={() => setCreating(true)}>+ New user</Button>} />
      <Card><Table id="user" rows={users.data ?? undefined} columns={columns} rowKey={(u) => u.username} loading={users.loading} error={users.error} /></Card>
      {linking && <LinkGoogle user={linking} onClose={() => setLinking(null)} onSaved={() => { setLinking(null); users.reload() }} />}
      {creating && (
        <Modal title="New user" testId="user-form" onClose={() => setCreating(false)}>
          <form onSubmit={create} className="grid grid-cols-2 gap-3">
            <Field label="Username"><input {...bind('username')} pattern="[a-z0-9._\-]{3,50}" /></Field>
            <Field label="Full name"><input {...bind('fullName')} /></Field>
            <Field label="Password (10+ characters)"><input {...bind('password')} type="password" minLength={10} autoComplete="new-password" /></Field>
            <Field label="Role"><select {...bind('role')}>{ROLES.map((r) => <option key={r}>{r}</option>)}</select></Field>
            <Button type="submit" className="col-span-2" data-testid="user-submit">Create user</Button>
          </form>
        </Modal>
      )}
    </>
  )
}

function LinkGoogle({ user, onClose, onSaved }: { user: User; onClose: () => void; onSaved: () => void }) {
  const run = useAction()
  const [email, setEmail] = useState(user.email ?? '')
  const save = async (e: FormEvent) => {
    e.preventDefault()
    const body = { fullName: user.fullName, role: user.role, enabled: user.enabled, email }
    if (await run(() => http.put(`/users/${user.id}`, body), email ? 'Google account linked' : 'Google link removed')) onSaved()
  }
  return (
    <Modal title={`Google sign-in for ${user.username}`} testId="link-form" onClose={onClose}>
      <form onSubmit={save} className="flex flex-col gap-3">
        <Field label="Gmail or Google Workspace address (empty removes the link)">
          <input className="input" type="email" data-testid="link-email" maxLength={254} value={email} onChange={(e) => setEmail(e.target.value)} />
        </Field>
        <Button type="submit" data-testid="link-save">Save</Button>
      </form>
    </Modal>
  )
}

export function Audit() {
  const [filters, setFilters] = useState({ actor: '', action: '', entityId: '' })
  const [page, setPage] = useState(0)
  const list = useGet<Page<AuditRow>>('/audit-logs', { ...filters, page, size: 25 })
  return (
    <>
      <PageHeader title="Audit trail" subtitle="Append-only record of sensitive operations" />
      <Card>
        <div className="mb-3 flex flex-wrap gap-2">
          {(['actor', 'action', 'entityId'] as const).map((k) => (
            <input key={k} className="input" data-testid={`audit-${k}`} placeholder={`Exact ${k}`} value={filters[k]} onChange={(e) => { setFilters({ ...filters, [k]: e.target.value }); setPage(0) }} />
          ))}
        </div>
        <Table id="audit" rows={list.data?.content} rowKey={(a) => String(a.id)} loading={list.loading} error={list.error} columns={[
          { header: 'Time', cell: (a) => <span className="text-xs text-muted">{when(a.createdAt)}</span> },
          { header: 'Actor', cell: (a) => a.actor },
          { header: 'Action', cell: (a) => label(a.action) },
          { header: 'Entity', cell: (a) => `${a.entityType} ${a.entityId}` },
          { header: 'Detail', cell: (a) => <span className="text-xs">{a.detail}</span>, className: 'max-w-md' },
        ]} />
        <Pager page={list.data} onPage={setPage} />
      </Card>
    </>
  )
}
