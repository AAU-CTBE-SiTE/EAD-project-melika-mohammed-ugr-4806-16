// The only file that talks to the backend.
import { getToken, logOut } from './session.ts'

const BASE_URL = import.meta.env.VITE_API_BASE_URL
if (!BASE_URL) {
  throw new Error('VITE_API_BASE_URL is missing. Copy .env.example to .env and start again.')
}

// An error with a message for the user. fieldErrors has one message per wrong form field.
export class ApiError extends Error {
  fieldErrors: Record<string, string>

  constructor(message: string, fieldErrors: Record<string, string> = {}) {
    super(message)
    this.fieldErrors = fieldErrors
  }
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  // Login and register never send a token, because an old one would be refused.
  const token = path.startsWith('/api/auth/') ? null : getToken()
  const headers: Record<string, string> = {}
  if (token) headers.Authorization = `Bearer ${token}`
  if (body) headers['Content-Type'] = 'application/json'

  let response: Response
  try {
    response = await fetch(BASE_URL + path, {
      method,
      headers,
      body: body ? JSON.stringify(body) : undefined,
    })
  } catch {
    // fetch fails like this only when no answer arrives at all.
    throw new ApiError('Cannot reach the server. Check that the backend is running.')
  }

  if (!response.ok) {
    // A 401 with a token means the token expired. A 401 without one is a wrong password.
    if (response.status === 401 && token) logOut('expired')
    throw await toApiError(response)
  }
  return response.json()
}

// The backend sends errors as ProblemDetail: { title, status, detail, errors }.
async function toApiError(response: Response) {
  const problem = await response.json().catch(() => ({})) // The body may not be JSON.
  // Without a detail, the error comes from the Gateway itself, for example because a service is stopped.
  const message =
    problem.detail ??
    (response.status >= 500
      ? 'A part of the system is not available now. Try again in a moment.'
      : `The server answered with an error (${response.status}).`)
  return new ApiError(message, problem.errors)
}

// ---- Types: the same fields as the DTOs in the backend ----

export const EQUB_STATUSES = ['DRAFT', 'OPEN', 'ACTIVE', 'COMPLETED', 'CANCELLED'] as const
export type EqubStatus = (typeof EQUB_STATUSES)[number]

export const PAYMENT_STATUSES = ['SUBMITTED', 'CONFIRMED', 'REJECTED'] as const
export type PaymentStatus = (typeof PAYMENT_STATUSES)[number]

export type Equb = {
  id: number
  name: string
  contributionAmount: number
  memberLimit: number
  roundDays: number
  startDate: string | null
  status: EqubStatus
  memberCount: number
  paidRounds: number
}
export type NewEqub = {
  name: string
  contributionAmount: number | null
  memberLimit: number | null
  roundDays: number | null
}
export type Member = { userId: number; username: string }
export type Round = {
  roundNo: number
  recipient: Member
  status: 'COLLECTING' | 'PAID_OUT'
  dueDate: string
  paidOutAt: string | null
}
// Only an ADMIN gets "members", and only a member gets "ownStatus".
export type RoundStatus = {
  roundNo: number
  paidCount: number
  memberCount: number
  ownStatus?: PaymentStatus | 'NOT_SUBMITTED'
  members?: (Member & { paid: boolean })[]
}
export type MyEqub = { equb: Equb; payoutTurn: number | null; payoutDueDate: string | null }
export type Payment = {
  id: number
  equbId: number
  roundNo: number
  username: string
  amount: number
  reference: string
  status: PaymentStatus
  submittedAt: string
}
type Page<T> = { content: T[]; page: number; totalElements: number; totalPages: number }

// ---- Login ----

export function login(username: string, password: string) {
  return request<{ token: string }>('POST', '/api/auth/login', { username, password })
}

export function register(username: string, password: string) {
  return request<{ username: string }>('POST', '/api/auth/register', { username, password })
}

// ---- Read equbs ----

// page starts at 0, as in the backend. Without a status it returns every equb.
export function getEqubs(status: EqubStatus | null, page: number, size: number) {
  return request<Page<Equb>>('GET', `/api/equbs?${listQuery(status, page, size)}`)
}

export function getEqub(id: number | string) {
  return request<{ equb: Equb; members: Member[] }>('GET', `/api/equbs/${id}`)
}

// The list is empty until the equb starts.
export function getRounds(id: number | string) {
  return request<Round[]>('GET', `/api/equbs/${id}/rounds`)
}

export function getMyEqubs() {
  return request<MyEqub[]>('GET', '/api/equbs/mine')
}

// Who has paid in the current round. This asks payment-service, so it can fail when the rest works.
export function getRoundStatus(id: number) {
  return request<RoundStatus>('GET', `/api/equbs/${id}/rounds/current/status`)
}

// Asks for a page with one equb, because only the total is needed.
export async function countEqubs(status: EqubStatus) {
  return (await getEqubs(status, 0, 1)).totalElements
}

// Every active equb with the round that collects money now, for the Overview of the ADMIN.
// The backend gives at most 100 equbs on one page.
export async function getActiveEqubs() {
  const first = await getEqubs('ACTIVE', 0, 100)
  const equbs = first.content
  for (let page = 1; page < first.totalPages; page++) {
    equbs.push(...(await getEqubs('ACTIVE', page, 100)).content)
  }
  return Promise.all(equbs.map(async (equb) => ({ equb, currentRound: findCurrentRound(await getRounds(equb.id)) })))
}
export type ActiveEqub = { equb: Equb; currentRound?: Round }

// ---- Change equbs ----

export function createEqub(equb: NewEqub) {
  return request<Equb>('POST', '/api/equbs', equb)
}

export function changeEqub(id: number, action: 'open' | 'start' | 'cancel' | 'join') {
  return request<unknown>('POST', `/api/equbs/${id}/${action}`)
}

// Returns the round that was paid out.
export function payOut(id: number) {
  return request<Round>('POST', `/api/equbs/${id}/rounds/current/payout`)
}

// ---- Payments ----

// An ADMIN gets all payments, and a USER only their own. The backend decides this from the token.
export async function getPayments(status: PaymentStatus | null, page: number, size: number) {
  const result = await request<Page<Payment>>('GET', `/api/payments?${listQuery(status, page, size)}`)
  // A payment has only the id of its equb. Each name is asked for once.
  const ids = [...new Set(result.content.map((payment) => payment.equbId))]
  const names = new Map(await Promise.all(ids.map(async (id) => [id, await getEqubName(id)] as const)))
  return {
    ...result,
    content: result.content.map((payment) => ({ ...payment, equbName: names.get(payment.equbId)! })),
  }
}
export type NamedPayment = Payment & { equbName: string }

export function submitPayment(equbId: number, amount: number, reference: string) {
  return request<Payment>('POST', '/api/payments', { equbId, amount, reference })
}

export function decidePayment(id: number, decision: 'confirm' | 'reject') {
  return request<Payment>('POST', `/api/payments/${id}/${decision}`)
}

// The payments the member must still send: one for each active equb without a payment in this round.
export async function getPaymentsToSend(): Promise<PaymentToSend[]> {
  const active = (await getMyEqubs()).map((mine) => mine.equb).filter((equb) => equb.status === 'ACTIVE')
  const all = await Promise.all(
    active.map(async (equb) => {
      const [status, rounds] = await Promise.all([getRoundStatus(equb.id), getRounds(equb.id)])
      return { equb, round: findCurrentRound(rounds)!, ownStatus: status.ownStatus }
    }),
  )
  return all.filter(({ ownStatus }) => ownStatus === 'NOT_SUBMITTED' || ownStatus === 'REJECTED')
}
export type PaymentToSend = { equb: Equb; round: Round; ownStatus: RoundStatus['ownStatus'] }

// ---- Small helpers ----

function listQuery(status: string | null, page: number, size: number) {
  const query = new URLSearchParams({ page: String(page), size: String(size) })
  if (status) query.set('status', status)
  return query
}

// If equb-service is down, the list of payments still works, with a number in place of the name.
function getEqubName(id: number) {
  return getEqub(id).then(
    ({ equb }) => equb.name,
    () => `Equb ${id}`,
  )
}

export function findCurrentRound(rounds: Round[]) {
  return rounds.find((round) => round.status === 'COLLECTING')
}

export function hasStarted(equb: Equb) {
  return equb.status === 'ACTIVE' || equb.status === 'COMPLETED'
}

// What one member receives. After the start nobody can join, so the pot is fixed.
// Before the start this is the pot of a full equb.
export function potOf(equb: Equb) {
  return equb.contributionAmount * (hasStarted(equb) ? equb.memberCount : equb.memberLimit)
}
