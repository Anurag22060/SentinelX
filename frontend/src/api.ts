import axios, { AxiosError } from 'axios'

export type Role = 'ADMIN' | 'FRAUD_ANALYST' | 'INVESTIGATOR' | 'AUDITOR'
export type RiskLevel = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL'
export interface User { id: number; username: string; fullName: string; role: Role; enabled: boolean; email: string | null }
export interface Account {
  accountNumber: string; holderName: string; currency: string; balance: number; heldAmount: number
  availableBalance: number; singleTxnLimit: number; dailyLimit: number; homeCountry: string
  status: 'ACTIVE' | 'FROZEN' | 'CLOSED'; statusReason: string | null; riskScore: number; riskLevel: RiskLevel
}
export interface RuleHit { ruleCode: string; ruleName: string; score: number; explanation: string }
export interface Txn {
  reference: string; accountNumber: string; holderName: string; amount: number; currency: string; type: string
  merchant: string; country: string; city: string | null; deviceId: string; deviceInfo: string | null
  timestamp: string; status: string; failureReason: string | null; riskScore: number; riskLevel: RiskLevel
  ruleHits: RuleHit[]; alertReference: string | null; createdBy: string; decidedBy: string | null
  decisionNote: string | null
}
export interface Alert {
  reference: string; transactionReference: string; accountNumber: string; holderName: string; amount: number
  currency: string; riskScore: number; riskLevel: RiskLevel; status: string; summary: string
  investigationReference: string | null; createdAt: string
}
export interface Investigation {
  reference: string; status: string; priority: string; assignee: string | null; createdBy: string
  createdAt: string; alertReference: string; transactionReference: string; accountNumber: string
  riskScore: number; allowedTransitions: string[]
  history: { type: string; detail: string; actor: string; createdAt: string }[]
}
export interface Rule {
  code: string; name: string; description: string; enabled: boolean; weight: number
  threshold: number | null; windowSeconds: number | null
}
export interface Audit {
  id: number; actor: string; action: string; entityType: string; entityId: string; detail: string | null
  createdAt: string
}
export interface Page<T> { content: T[]; page: number; size: number; totalElements: number; totalPages: number }

const TOKEN_KEY = 'sentinelx.token'
export const token = {
  get: () => sessionStorage.getItem(TOKEN_KEY),
  set: (value: string) => sessionStorage.setItem(TOKEN_KEY, value),
  clear: () => sessionStorage.removeItem(TOKEN_KEY),
}

export const http = axios.create({ baseURL: `${import.meta.env.VITE_API_URL ?? ''}/api` })

http.interceptors.request.use((config) => {
  const value = token.get()
  if (value) config.headers.Authorization = `Bearer ${value}`
  return config
})

http.interceptors.response.use(undefined, (error: AxiosError) => {
  if (error.response?.status === 401 && !['/auth/login', '/auth/google'].includes(error.config?.url ?? '')) {
    token.clear()
    window.location.assign('/login')
  }
  return Promise.reject(error)
})

export function errorMessage(error: unknown): string {
  if (axios.isAxiosError(error)) {
    const body = error.response?.data as { message?: string; fieldErrors?: { field: string; message: string }[] }
    if (body?.fieldErrors?.length) return body.fieldErrors.map((f) => `${f.field}: ${f.message}`).join('; ')
    if (body?.message) return body.message
  }
  return 'Something went wrong. Please try again.'
}

export const money = (value: number, currency = 'USD') =>
  new Intl.NumberFormat('en-US', { style: 'currency', currency }).format(value)
export const when = (iso: string) => new Date(iso).toLocaleString()
export const label = (value: string) => value.replaceAll('_', ' ')
