import { useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { http, money, type Account, type Page, type Txn } from '../api'
import { useAuth } from '../auth'
import { Badge, Button, Card, Facts, Field, Modal, PageHeader, Pager, RiskMeter, Table, useAction, useGet, type Column } from '../ui'
import { txnColumns } from './Transactions'

const columns: Column<Account>[] = [
  { header: 'Account', cell: (a) => <code className="text-xs">{a.accountNumber}</code> },
  { header: 'Holder', cell: (a) => a.holderName },
  { header: 'Balance', cell: (a) => money(a.balance, a.currency) },
  { header: 'Held', cell: (a) => money(a.heldAmount, a.currency) },
  { header: 'Risk profile', cell: (a) => <RiskMeter score={a.riskScore} level={a.riskLevel} /> },
  { header: 'Status', cell: (a) => <Badge value={a.status} /> },
]

export function Accounts() {
  const { is } = useAuth()
  const navigate = useNavigate()
  const [query, setQuery] = useState('')
  const [status, setStatus] = useState('')
  const [page, setPage] = useState(0)
  const [creating, setCreating] = useState(false)
  const list = useGet<Page<Account>>('/accounts', { query, status, page, size: 15 })
  return (
    <>
      <PageHeader title="Accounts" subtitle="Balances, limits and risk profiles"
        actions={is('ADMIN', 'FRAUD_ANALYST') && <Button data-testid="new-account" onClick={() => setCreating(true)}>+ New account</Button>} />
      <Card>
        <div className="mb-3 flex flex-wrap gap-2">
          <input className="input flex-1" data-testid="account-search" placeholder="Search number or holder" value={query} onChange={(e) => { setQuery(e.target.value); setPage(0) }} />
          <select className="input" aria-label="Status" data-testid="account-status-filter" value={status} onChange={(e) => { setStatus(e.target.value); setPage(0) }}>
            <option value="">All statuses</option><option>ACTIVE</option><option>FROZEN</option><option>CLOSED</option>
          </select>
        </div>
        <Table id="account" rows={list.data?.content} columns={columns} rowKey={(a) => a.accountNumber} onRow={(a) => navigate(`/accounts/${a.accountNumber}`)} loading={list.loading} error={list.error} />
        <Pager page={list.data} onPage={setPage} />
      </Card>
      {creating && <CreateAccount onClose={() => setCreating(false)} onDone={(n) => navigate(`/accounts/${n}`)} />}
    </>
  )
}

function CreateAccount({ onClose, onDone }: { onClose: () => void; onDone: (number: string) => void }) {
  const run = useAction()
  const [form, setForm] = useState({ holderName: '', currency: 'USD', openingBalance: '', homeCountry: 'US' })
  const bind = (name: keyof typeof form, id: string) => ({
    className: 'input', 'data-testid': id, value: form[name], required: true,
    onChange: (e: { target: { value: string } }) => setForm({ ...form, [name]: e.target.value }),
  })
  const submit = (e: FormEvent) => {
    e.preventDefault()
    run(async () => onDone((await http.post<Account>('/accounts', form)).data.accountNumber), 'Account created')
  }
  return (
    <Modal title="New account" onClose={onClose} testId="account-form">
      <form onSubmit={submit} className="grid grid-cols-2 gap-3">
        <Field label="Holder name"><input {...bind('holderName', 'acc-holder')} maxLength={100} /></Field>
        <Field label="Currency"><select {...bind('currency', 'acc-currency')}>{['USD', 'EUR', 'GBP', 'INR', 'SGD', 'AED'].map((c) => <option key={c}>{c}</option>)}</select></Field>
        <Field label="Opening balance"><input {...bind('openingBalance', 'acc-balance')} type="number" min="0" step="0.01" /></Field>
        <Field label="Home country (2 letters)"><input {...bind('homeCountry', 'acc-country')} maxLength={2} pattern="[A-Z]{2}" /></Field>
        <Button type="submit" className="col-span-2" data-testid="acc-submit">Create account</Button>
      </form>
    </Modal>
  )
}

export function AccountDetail() {
  const { number } = useParams()
  const { is } = useAuth()
  const run = useAction()
  const account = useGet<Account>(`/accounts/${number}`)
  const [page, setPage] = useState(0)
  const history = useGet<Page<Txn>>('/transactions', { accountNumber: number, page, size: 10 })
  const [reason, setReason] = useState('')
  const a = account.data

  if (account.error) return <p data-testid="load-error">⚠ {account.error}</p>
  if (!a) return <p className="text-muted">Loading…</p>

  const change = (verb: 'freeze' | 'unfreeze') => run(async () => {
    account.setData((await http.post<Account>(`/accounts/${number}/${verb}`, { reason })).data)
    setReason('')
  }, verb === 'freeze' ? 'Account frozen' : 'Account unfrozen')

  return (
    <>
      <PageHeader title={a.holderName} subtitle="Account details and risk profile" actions={<Link className="text-cyan" to="/accounts">← All accounts</Link>} />
      <Card className="mb-4">
        <Facts items={[
          ['Account number', <span data-testid="account-number">{a.accountNumber}</span>],
          ['Status', <Badge value={a.status} testId="account-status" />],
          ['Risk profile', <span data-testid="account-risk"><RiskMeter score={a.riskScore} level={a.riskLevel} /></span>],
          ['Balance', <span data-testid="account-balance">{money(a.balance, a.currency)}</span>],
          ['Held for review', money(a.heldAmount, a.currency)],
          ['Available', money(a.availableBalance, a.currency)],
          ['Single transaction limit', money(a.singleTxnLimit, a.currency)],
          ['Daily limit', money(a.dailyLimit, a.currency)],
          ['Home country', a.homeCountry],
        ]} />
        {a.statusReason && <p className="mb-0 text-sm">⚠ {a.statusReason}</p>}
        {is('ADMIN', 'FRAUD_ANALYST') && a.status !== 'CLOSED' && (
          <div className="mt-4 flex flex-wrap gap-2">
            <input className="input flex-1" data-testid="status-reason" placeholder="Reason for status change" maxLength={255} value={reason} onChange={(e) => setReason(e.target.value)} />
            {a.status === 'ACTIVE'
              ? <Button variant="danger" data-testid="freeze-btn" disabled={!reason.trim()} onClick={() => change('freeze')}>Freeze account</Button>
              : <Button data-testid="unfreeze-btn" disabled={!reason.trim()} onClick={() => change('unfreeze')}>Unfreeze account</Button>}
          </div>
        )}
      </Card>
      <Card title="Transaction history">
        <Table id="account-txn" rows={history.data?.content} columns={txnColumns} rowKey={(t) => t.reference} loading={history.loading} error={history.error} />
        <Pager page={history.data} onPage={setPage} />
      </Card>
    </>
  )
}
