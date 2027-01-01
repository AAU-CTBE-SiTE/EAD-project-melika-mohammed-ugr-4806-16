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
  const message = problem.detail ?? `The server answered with an error (${response.status}).`
  return new ApiError(message, problem.errors)
}

// ---- Types: the same fields as the DTOs in the backend ----

export const EQUB_STATUSES = ['DRAFT', 'OPEN', 'ACTIVE', 'COMPLETED', 'CANCELLED'] as const
export type EqubStatus = (typeof EQUB_STATUSES)[number]

export type Equb = {
  id: number
  name: string
  contributionAmount: number
  memberLimit: number
  roundDays: number
  startDate: string | null
  status: EqubStatus
}
type Member = { userId: number; username: string }
type Round = { roundNo: number; recipient: Member; status: 'COLLECTING' | 'PAID_OUT'; dueDate: string }
type MyEqub = { equb: Equb; payoutTurn: number | null; payoutDueDate: string | null }
type Page<T> = { content: T[]; page: number; totalElements: number; totalPages: number }

export type Payment = { id: number; equbId: number; roundNo: number; username: string; amount: number }

// One equb with what its card needs. currentRound is the round that collects money now.
export type EqubSummary = { equb: Equb; memberCount: number; paidRounds: number; currentRound?: Round }
export type MyEqubSummary = EqubSummary & Pick<MyEqub, 'payoutTurn' | 'payoutDueDate'>

// ---- Calls ----

export function login(username: string, password: string) {
  return request<{ token: string }>('POST', '/api/auth/login', { username, password })
}

export function register(username: string, password: string) {
  return request<{ username: string }>('POST', '/api/auth/register', { username, password })
}

// page starts at 0, as in the backend. Without a status it returns every equb.
export async function getEqubs(status: EqubStatus | null, page: number, size: number) {
  const query = new URLSearchParams({ page: String(page), size: String(size) })
  if (status) query.set('status', status)
  const result = await request<Page<Equb>>('GET', `/api/equbs?${query}`)
  return { ...result, content: await Promise.all(result.content.map(addNumbers)) }
}

export async function getMyEqubs(): Promise<MyEqubSummary[]> {
  const mine = await request<MyEqub[]>('GET', '/api/equbs/mine')
  return Promise.all(
    mine.map(async ({ equb, ...turn }) => ({ ...(await addNumbers(equb)), ...turn })),
  )
}

// Every active equb, for the totals of the ADMIN. The backend gives at most 100 on one page.
export async function getActiveEqubs() {
  const first = await getEqubs('ACTIVE', 0, 100)
  const all = first.content
  for (let page = 1; page < first.totalPages; page++) {
    all.push(...(await getEqubs('ACTIVE', page, 100)).content)
  }
  return all
}

// The oldest payments that an ADMIN must confirm or reject. totalElements counts all of them.
export function getWaitingPayments(size: number) {
  return request<Page<Payment>>('GET', `/api/payments?status=SUBMITTED&size=${size}`)
}

// Asks for a page with one equb, because only the total is needed.
export async function countEqubs(status: EqubStatus) {
  const result = await request<Page<Equb>>('GET', `/api/equbs?status=${status}&size=1`)
  return result.totalElements
}

// The list does not say how many members an equb has or how many rounds are paid out.
// So each card needs its own requests. They run at the same time.
async function addNumbers(equb: Equb): Promise<EqubSummary> {
  const [detail, rounds] = await Promise.all([
    request<{ members: Member[] }>('GET', `/api/equbs/${equb.id}`),
    hasStarted(equb) ? request<Round[]>('GET', `/api/equbs/${equb.id}/rounds`) : [],
  ])
  return {
    equb,
    memberCount: detail.members.length,
    paidRounds: rounds.filter((round) => round.status === 'PAID_OUT').length,
    currentRound: rounds.find((round) => round.status === 'COLLECTING'),
  }
}

export function hasStarted(equb: Equb) {
  return equb.status === 'ACTIVE' || equb.status === 'COMPLETED'
}

// What one member receives. After the start nobody can join, so the pot is fixed.
// Before the start this is the pot of a full equb.
export function potOf({ equb, memberCount }: EqubSummary) {
  return equb.contributionAmount * (hasStarted(equb) ? memberCount : equb.memberLimit)
}
