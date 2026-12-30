import { useState, type FormEvent } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { errorMessage, http, label, money, when, type Page, type Txn } from '../api'
import { useAuth } from '../auth'
import { Badge, Button, Card, Facts, Field, Modal, PageHeader, Pager, RiskMeter, Table, useAction, useGet } from '../ui'

export const txnColumns = [
  { header: 'Reference', cell: (t: Txn) => <code className="text-xs">{t.reference}</code> },
  { header: 'Time', cell: (t: Txn) => <span className="text-xs text-muted">{when(t.timestamp)}</span> },
  { header: 'Account', cell: (t: Txn) => <>{t.holderName}<div className="text-xs text-muted">{t.accountNumber}</div></> },
  { header: 'Merchant', cell: (t: Txn) => <>{t.merchant}<div className="text-xs text-muted">{t.type} · {t.country}</div></> },
  { header: 'Amount', cell: (t: Txn) => <span className="tabular-nums">{money(t.amount, t.currency)}</span>, className: 'text-right' },
  { header: 'Risk', cell: (t: Txn) => <RiskMeter score={t.riskScore} level={t.riskLevel} /> },
  { header: 'Status', cell: (t: Txn) => <Badge value={t.status} /> },
]

const STATUSES = ['APPROVED', 'FLAGGED', 'BLOCKED', 'REJECTED', 'FAILED']
const TYPES = ['PAYMENT', 'TRANSFER', 'WITHDRAWAL', 'DEPOSIT', 'REFUND']
const EMPTY = { accountNumber: '', amount: '', currency: 'USD', type: 'PAYMENT', merchant: '', country: 'US', city: '', deviceId: '' }

// crypto.randomUUID() is missing on plain-HTTP origins other than localhost; getRandomValues is not.
const newKey = () => Array.from(crypto.getRandomValues(new Uint8Array(16)), (b) => b.toString(16).padStart(2, '0')).join('')

export default function Transactions() {
  const { is } = useAuth()
  const [params] = useSearchParams()
  const [filters, setFilters] = useState({ query: params.get('query') ?? '', status: '', type: '', minRisk: '' })
  const [page, setPage] = useState(0)
  const list = useGet<Page<Txn>>('/transactions', { ...filters, page, size: 15 })
  const [selected, setSelected] = useState<Txn | null>(null)
  const [creating, setCreating] = useState(false)
  const filter = (patch: Partial<typeof filters>) => { setFilters({ ...filters, ...patch }); setPage(0) }

  return (
    <>
      <PageHeader title="Transactions" subtitle="Every attempt is scored by the detection engine"
        actions={is('ADMIN', 'FRAUD_ANALYST') && <Button data-testid="new-transaction" onClick={() => setCreating(true)}>+ New transaction</Button>} />
      <Card>
        <div className="mb-3 flex flex-wrap gap-2">
          <input className="input min-w-64 flex-1" data-testid="txn-search" placeholder="Search reference, merchant or account" value={filters.query} onChange={(e) => filter({ query: e.target.value })} />
          <select className="input" aria-label="Status" data-testid="txn-status-filter" value={filters.status} onChange={(e) => filter({ status: e.target.value })}>
            <option value="">All statuses</option>{STATUSES.map((s) => <option key={s}>{s}</option>)}
          </select>
          <select className="input" aria-label="Type" data-testid="txn-type-filter" value={filters.type} onChange={(e) => filter({ type: e.target.value })}>
            <option value="">All types</option>{TYPES.map((s) => <option key={s}>{s}</option>)}
          </select>
          <select className="input" aria-label="Minimum risk" data-testid="txn-min-risk" value={filters.minRisk} onChange={(e) => filter({ minRisk: e.target.value })}>
            <option value="">Any risk</option><option value="30">Medium and above</option><option value="60">High and above</option><option value="80">Critical only</option>
          </select>
        </div>
        <Table id="txn" rows={list.data?.content} columns={txnColumns} rowKey={(t) => t.reference} onRow={setSelected} loading={list.loading} error={list.error} />
        <Pager page={list.data} onPage={setPage} />
      </Card>
      {selected && <Detail txn={selected} onClose={() => setSelected(null)} onChange={(t) => { setSelected(t); list.reload() }} />}
      {creating && <Create onClose={() => setCreating(false)} onDone={(t) => { setCreating(false); setSelected(t); list.reload() }} />}
    </>
  )
}

function Detail({ txn, onClose, onChange }: { txn: Txn; onClose: () => void; onChange: (t: Txn) => void }) {
  const { is } = useAuth()
  const run = useAction()
  const [note, setNote] = useState('')
  const decide = (verb: 'approve' | 'reject') => run(async () => {
    const { data } = await http.patch<Txn>(`/transactions/${txn.reference}/${verb}`, { note })
    onChange(data)
  }, `Transaction ${verb === 'approve' ? 'approved' : 'rejected'}`)

  return (
    <Modal title={`Transaction ${txn.reference}`} onClose={onClose} testId="txn-detail">
      <Facts items={[
        ['Status', <Badge value={txn.status} testId="detail-status" />],
        ['Risk score', <span data-testid="detail-risk-score" data-value={txn.riskScore}><RiskMeter score={txn.riskScore} level={txn.riskLevel} /></span>],
        ['Amount', money(txn.amount, txn.currency)],
        ['Account', <Link className="text-cyan" to={`/accounts/${txn.accountNumber}`}>{txn.accountNumber}</Link>],
        ['Merchant', txn.merchant], ['Type', txn.type],
        ['Location', [txn.city, txn.country].filter(Boolean).join(', ')],
        ['Device', `${txn.deviceId}${txn.deviceInfo ? ` · ${txn.deviceInfo}` : ''}`],
        ['Timestamp', when(txn.timestamp)], ['Submitted by', txn.createdBy],
        ['Alert', txn.alertReference ?? '—'], ['Decided by', txn.decidedBy ?? '—'],
      ]} />
      {txn.failureReason && <p className="text-sm">⚠ Refused: {label(txn.failureReason)}</p>}
      <h3 className="mb-2 text-sm text-muted uppercase">Why this score</h3>
      {txn.ruleHits.length === 0 ? <p className="text-sm text-muted">No detection rule fired.</p> : (
        <ul className="m-0 flex list-none flex-col gap-2 p-0">
          {txn.ruleHits.map((h) => (
            <li key={h.ruleCode} data-testid="detail-rule-hit" data-rule={h.ruleCode} className="rounded-lg bg-surface-2 p-2 text-sm">
              <b>{h.ruleName}</b> <span className="text-cyan">+{h.score}</span><div className="text-muted">{h.explanation}</div>
            </li>
          ))}
        </ul>
      )}
      {txn.status === 'FLAGGED' && is('ADMIN', 'FRAUD_ANALYST') && (
        <div className="mt-4 flex flex-wrap items-center gap-2">
          <input className="input flex-1" data-testid="decision-note" placeholder="Decision note" value={note} maxLength={500} onChange={(e) => setNote(e.target.value)} />
          <Button data-testid="approve-btn" onClick={() => decide('approve')}>Approve</Button>
          <Button variant="danger" data-testid="reject-btn" onClick={() => decide('reject')}>Reject</Button>
        </div>
      )}
    </Modal>
  )
}

function Create({ onClose, onDone }: { onClose: () => void; onDone: (t: Txn) => void }) {
  const run = useAction()
  const [form, setForm] = useState(EMPTY)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  // One key per opened form, so a double submit cannot create two transactions.
  const [key, setKey] = useState(newKey)

  const bind = (name: keyof typeof EMPTY) => ({
    className: 'input', 'data-testid': `txn-${name === 'accountNumber' ? 'account' : name === 'deviceId' ? 'device' : name}`,
    value: form[name],
    onChange: (e: { target: { value: string } }) => { setForm({ ...form, [name]: e.target.value }); setKey(newKey()) },
  })

  async function submit(e: FormEvent) {
    e.preventDefault()
    setBusy(true)
    setError('')
    let created: Txn | null = null
    await run(async () => {
      try {
        const { data } = await http.post<Txn>('/transactions', { ...form, amount: form.amount }, { headers: { 'Idempotency-Key': key } })
        created = data
      } catch (err) {
        setError(errorMessage(err))
        throw err
      }
    }, 'Transaction submitted')
    setBusy(false)
    if (created) onDone(created)
  }

  return (
    <Modal title="New transaction" onClose={onClose} testId="txn-form">
      <form onSubmit={submit} className="grid grid-cols-2 gap-3">
        <Field label="Account number"><input {...bind('accountNumber')} required /></Field>
        <Field label="Amount"><input {...bind('amount')} required type="number" step="0.01" min="0.01" /></Field>
        <Field label="Currency"><select {...bind('currency')}>{['USD', 'EUR', 'GBP', 'INR', 'SGD', 'AED'].map((c) => <option key={c}>{c}</option>)}</select></Field>
        <Field label="Type"><select {...bind('type')}>{TYPES.map((c) => <option key={c}>{c}</option>)}</select></Field>
        <Field label="Merchant"><input {...bind('merchant')} required maxLength={100} /></Field>
        <Field label="Country (2 letters)"><input {...bind('country')} required maxLength={2} pattern="[A-Z]{2}" /></Field>
        <Field label="City"><input {...bind('city')} maxLength={80} /></Field>
        <Field label="Device ID"><input {...bind('deviceId')} required maxLength={80} /></Field>
        {error && <p role="alert" data-testid="form-error" className="col-span-2 m-0 text-sm">⚠ {error}</p>}
        <Button type="submit" className="col-span-2" data-testid="txn-submit" disabled={busy}>Submit for scoring</Button>
      </form>
    </Modal>
  )
}
