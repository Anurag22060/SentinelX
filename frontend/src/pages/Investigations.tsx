import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { http, label, money, when, type Alert, type Investigation, type Page } from '../api'
import { useAuth } from '../auth'
import { Badge, Button, Card, Facts, PageHeader, Pager, RiskMeter, Table, useAction, useGet, type Column } from '../ui'

export function Alerts() {
  const { is } = useAuth()
  const navigate = useNavigate()
  const run = useAction()
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(0)
  const list = useGet<Page<Alert>>('/alerts', { status, page, size: 15 })
  const open = (alertReference: string) => run(async () => {
    const { data } = await http.post<Investigation>('/investigations', { alertReference })
    navigate(`/investigations/${data.reference}`)
  }, 'Investigation opened')

  const columns: Column<Alert>[] = [
    { header: 'Alert', cell: (a) => <><code className="text-xs">{a.reference}</code><div className="text-xs text-muted">{when(a.createdAt)}</div></> },
    { header: 'Account', cell: (a) => <>{a.holderName}<div className="text-xs text-muted">{a.accountNumber}</div></> },
    { header: 'Amount', cell: (a) => money(a.amount, a.currency) },
    { header: 'Risk', cell: (a) => <RiskMeter score={a.riskScore} level={a.riskLevel} /> },
    { header: 'Why flagged', cell: (a) => <span className="text-xs">{a.summary}</span>, className: 'max-w-sm' },
    { header: 'Status', cell: (a) => <Badge value={a.status} /> },
    {
      header: 'Case', cell: (a) => a.investigationReference
        ? <Link className="text-cyan" data-testid="view-investigation" to={`/investigations/${a.investigationReference}`}>View</Link>
        : a.status === 'OPEN' && is('ADMIN', 'FRAUD_ANALYST', 'INVESTIGATOR')
          ? <Button variant="ghost" data-testid="open-investigation" onClick={() => open(a.reference)}>Investigate</Button> : '—',
    },
  ]

  return (
    <>
      <PageHeader title="Fraud alerts" subtitle="Raised automatically for flagged and blocked transactions"
        actions={<select className="input" aria-label="Status" data-testid="alert-status-filter" value={status} onChange={(e) => { setStatus(e.target.value); setPage(0) }}>
          <option value="">All statuses</option>{['OPEN', 'INVESTIGATING', 'CONFIRMED_FRAUD', 'FALSE_POSITIVE', 'RESOLVED'].map((s) => <option key={s}>{s}</option>)}
        </select>} />
      <Card>
        <Table id="alert" rows={list.data?.content} columns={columns} rowKey={(a) => a.reference} loading={list.loading} error={list.error} />
        <Pager page={list.data} onPage={setPage} />
      </Card>
    </>
  )
}

export function Investigations() {
  const navigate = useNavigate()
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(0)
  const list = useGet<Page<Investigation>>('/investigations', { status, page, size: 15 })
  const columns: Column<Investigation>[] = [
    { header: 'Case', cell: (i) => <code className="text-xs">{i.reference}</code> },
    { header: 'Account', cell: (i) => i.accountNumber },
    { header: 'Priority', cell: (i) => <Badge value={i.priority} /> },
    { header: 'Status', cell: (i) => <Badge value={i.status} /> },
    { header: 'Assignee', cell: (i) => i.assignee ?? <span className="text-muted">Unassigned</span> },
    { header: 'Opened', cell: (i) => <span className="text-xs text-muted">{when(i.createdAt)}</span> },
  ]
  return (
    <>
      <PageHeader title="Investigation centre" subtitle="Case workflow with an append-only history"
        actions={<select className="input" aria-label="Status" data-testid="inv-status-filter" value={status} onChange={(e) => { setStatus(e.target.value); setPage(0) }}>
          <option value="">All statuses</option>{['OPEN', 'UNDER_INVESTIGATION', 'CONFIRMED_FRAUD', 'FALSE_POSITIVE', 'CLOSED'].map((s) => <option key={s}>{s}</option>)}
        </select>} />
      <Card>
        <Table id="inv" rows={list.data?.content} columns={columns} rowKey={(i) => i.reference} onRow={(i) => navigate(`/investigations/${i.reference}`)} loading={list.loading} error={list.error} />
        <Pager page={list.data} onPage={setPage} />
      </Card>
    </>
  )
}

export function InvestigationDetail() {
  const { reference } = useParams()
  const { is, user } = useAuth()
  const run = useAction()
  const { data: inv, error, setData } = useGet<Investigation>(`/investigations/${reference}`)
  const assignees = useGet<string[]>('/users/assignees')
  const [note, setNote] = useState('')
  const [comment, setComment] = useState('')
  const [assignee, setAssignee] = useState('')

  if (error) return <p data-testid="load-error">⚠ {error}</p>
  if (!inv) return <p className="text-muted">Loading…</p>

  const base = `/investigations/${reference}`
  const send = (method: 'post' | 'patch', path: string, body: object, message: string) =>
    run(async () => setData((await http[method]<Investigation>(base + path, body)).data), message)
  const staff = is('ADMIN', 'FRAUD_ANALYST', 'INVESTIGATOR') && inv.status !== 'CLOSED'
  const transitions = inv.allowedTransitions.filter((t) => !['CONFIRMED_FRAUD', 'FALSE_POSITIVE'].includes(t) || is('ADMIN', 'INVESTIGATOR'))
  const choices = is('INVESTIGATOR') ? [user!.username] : assignees.data ?? []

  return (
    <>
      <PageHeader title={`Investigation ${inv.reference}`} actions={<Link className="text-cyan" to="/investigations">← All cases</Link>} />
      <div className="grid gap-4 xl:grid-cols-[1fr_1fr]">
        <div className="flex flex-col gap-4">
          <Card title="Case">
            <Facts items={[
              ['Status', <Badge value={inv.status} testId="inv-status" />],
              ['Priority', <Badge value={inv.priority} testId="inv-priority" />],
              ['Assignee', <span data-testid="inv-assignee">{inv.assignee ?? 'Unassigned'}</span>],
              ['Alert', inv.alertReference],
              ['Transaction', <Link className="text-cyan" to={`/transactions?query=${inv.transactionReference}`}>{inv.transactionReference}</Link>],
              ['Account', <Link className="text-cyan" to={`/accounts/${inv.accountNumber}`}>{inv.accountNumber}</Link>],
              ['Risk score', inv.riskScore], ['Opened by', inv.createdBy], ['Opened', when(inv.createdAt)],
            ]} />
          </Card>
          {staff && (
            <Card title="Actions">
              <div className="flex flex-col gap-3">
                <div className="flex flex-wrap gap-2">
                  <select className="input" aria-label="Priority" data-testid="priority-select" value={inv.priority} onChange={(e) => send('patch', '/priority', { priority: e.target.value }, 'Priority updated')}>
                    {['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'].map((p) => <option key={p}>{p}</option>)}
                  </select>
                  <select className="input" aria-label="Assignee" data-testid="assignee-select" value={assignee} onChange={(e) => setAssignee(e.target.value)}>
                    <option value="">Choose investigator</option>{choices.map((a) => <option key={a}>{a}</option>)}
                  </select>
                  <Button variant="ghost" data-testid="assign-btn" disabled={!assignee} onClick={() => send('patch', '/assignee', { assignee }, 'Investigator assigned')}>Assign</Button>
                </div>
                <div className="flex gap-2">
                  <input className="input flex-1" data-testid="note-input" placeholder="Add an investigation note" maxLength={2000} value={note} onChange={(e) => setNote(e.target.value)} />
                  <Button data-testid="add-note" disabled={!note.trim()} onClick={async () => { if (await send('post', '/notes', { note }, 'Note added')) setNote('') }}>Add note</Button>
                </div>
                {transitions.length > 0 && (
                  <div className="flex flex-wrap gap-2">
                    <input className="input flex-1" data-testid="status-comment" placeholder="Comment (required for a decision)" maxLength={1000} value={comment} onChange={(e) => setComment(e.target.value)} />
                    {transitions.map((t) => (
                      <Button key={t} variant={t === 'CONFIRMED_FRAUD' ? 'danger' : 'ghost'} data-testid={`status-btn-${t}`}
                        onClick={async () => { if (await send('patch', '/status', { status: t, comment }, `Case moved to ${label(t)}`)) setComment('') }}>
                        {t === 'CLOSED' ? 'Close case' : `Mark ${label(t).toLowerCase()}`}
                      </Button>
                    ))}
                  </div>
                )}
              </div>
            </Card>
          )}
        </div>
        <Card title="History">
          <ol className="m-0 list-none border-l-2 border-line p-0 pl-4">
            {inv.history.map((e, i) => (
              <li key={i} data-testid="timeline-event" data-type={e.type} className="relative mb-4">
                <span className="absolute top-1.5 -left-[23px] h-3 w-3 rounded-full bg-cyan" />
                <div className="text-sm font-medium">{label(e.type)}</div>
                <div className="text-sm break-words">{e.detail}</div>
                <div className="text-xs text-muted">{e.actor} · {when(e.createdAt)}</div>
              </li>
            ))}
          </ol>
        </Card>
      </div>
    </>
  )
}
