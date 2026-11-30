/**
 * In-memory stand-in for the quotes API until the screens are joined to the backend.
 * It follows the contract's rules closely enough to show every screen state, including errors.
 */
import { ApiError } from './http'
import type { Quote, QuoteRequest, Region } from './quotes'
import { addDays, ageOn, todayInNairobi, tripDays } from '@/dates'

const RATES: Record<Region, number> = { AFRICA: 150, EUROPE: 350, WORLDWIDE: 600 }
const DAY_MS = 24 * 60 * 60 * 1000
const QUOTE_VALID_MS = 7 * DAY_MS

interface StoredQuote extends QuoteRequest {
  id: number
  regionRate: number
  premium: number
  status: 'QUOTED' | 'BOUGHT' | 'CANCELLED'
  createdAt: string
  decidedAt: string | null
  policyNumber: string | null
}

const store = new Map<number, StoredQuote>()
let nextId = 1

function premiumFor(rate: number, days: number, age: number): number {
  const loading = age >= 65 ? 1.5 : 1
  return Math.round(rate * days * loading * 100) / 100
}

function save(request: QuoteRequest, createdAt: Date): StoredQuote {
  const age = ageOn(request.dateOfBirth, request.startDate)
  const days = tripDays(request.startDate, request.endDate)
  const quote: StoredQuote = {
    ...request,
    id: nextId++,
    regionRate: RATES[request.region],
    premium: premiumFor(RATES[request.region], days, age),
    status: 'QUOTED',
    createdAt: createdAt.toISOString(),
    decidedAt: null,
    policyNumber: null,
  }
  store.set(quote.id, quote)
  return quote
}

function toResponse(q: StoredQuote, now = new Date()): Quote {
  const expiresAt = new Date(new Date(q.createdAt).getTime() + QUOTE_VALID_MS)
  const travellerAge = ageOn(q.dateOfBirth, q.startDate)
  return {
    ...q,
    tripDays: tripDays(q.startDate, q.endDate),
    travellerAge,
    ageLoading: travellerAge >= 65 ? 1.5 : 1,
    currency: 'KES',
    status: q.status === 'QUOTED' && now >= expiresAt ? 'EXPIRED' : q.status,
    expiresAt: expiresAt.toISOString(),
  }
}

function purchase(q: StoredQuote, at: Date) {
  q.status = 'BOUGHT'
  q.decidedAt = at.toISOString()
  q.policyNumber = `TRV-${at.getFullYear()}-${q.id}`
}

function seed() {
  const now = Date.now()
  const today = todayInNairobi()
  save(
    {
      travellerName: 'Wanjiru Kamau',
      dateOfBirth: '1958-03-14',
      startDate: addDays(today, 10),
      endDate: addDays(today, 19),
      region: 'EUROPE',
    },
    new Date(now - 60 * 60 * 1000),
  )
  save(
    {
      travellerName: 'Otieno Ochieng',
      dateOfBirth: '1990-06-02',
      startDate: addDays(today, 36),
      endDate: addDays(today, 43),
      region: 'AFRICA',
    },
    new Date(now - 10 * DAY_MS),
  )
  const amina = save(
    {
      travellerName: 'Amina Hassan',
      dateOfBirth: '1985-09-21',
      startDate: addDays(today, 15),
      endDate: addDays(today, 35),
      region: 'WORLDWIDE',
    },
    new Date(now - 3 * DAY_MS),
  )
  purchase(amina, new Date(now - 2 * DAY_MS))
  const peter = save(
    {
      travellerName: 'Peter Mwangi',
      dateOfBirth: '1955-01-10',
      startDate: addDays(today, 5),
      endDate: addDays(today, 9),
      region: 'AFRICA',
    },
    new Date(now - 2 * DAY_MS),
  )
  purchase(peter, new Date(now - DAY_MS))
}
seed()

function delay(signal?: AbortSignal, ms = 400): Promise<void> {
  return new Promise((resolve, reject) => {
    if (signal?.aborted) return reject(signal.reason)
    const timer = setTimeout(resolve, ms)
    signal?.addEventListener('abort', () => {
      clearTimeout(timer)
      reject(signal.reason)
    })
  })
}

function validationError(errors: Record<string, string>): ApiError {
  return new ApiError(400, {
    status: 400,
    title: 'Bad Request',
    detail: 'Validation failed',
    errors,
  })
}

function conflict(detail: string): ApiError {
  return new ApiError(409, { status: 409, title: 'Conflict', detail })
}

function find(id: number): StoredQuote {
  const quote = store.get(id)
  if (!quote)
    throw new ApiError(404, { status: 404, title: 'Not Found', detail: `Quote ${id} not found` })
  return quote
}

function validate(body: QuoteRequest): Record<string, string> {
  const errors: Record<string, string> = {}
  const today = todayInNairobi()
  const name = body.travellerName?.trim() ?? ''
  if (!name) errors.travellerName = 'Name is required'
  else if (name.length > 100) errors.travellerName = 'Name must be at most 100 characters'

  if (!body.dateOfBirth) errors.dateOfBirth = 'Date of birth is required'
  else if (body.dateOfBirth >= today) errors.dateOfBirth = 'Date of birth must be in the past'

  if (!body.startDate) errors.startDate = 'Start date is required'
  else if (body.startDate < today) errors.startDate = 'Start date cannot be in the past'

  if (!body.endDate) errors.endDate = 'End date is required'
  else if (body.startDate && body.endDate <= body.startDate)
    errors.endDate = 'End date must be after the start date'
  else if (body.startDate && tripDays(body.startDate, body.endDate) > 365)
    errors.endDate = 'Trips can be at most 365 days'

  if (!errors.dateOfBirth && body.startDate && ageOn(body.dateOfBirth, body.startDate) > 120)
    errors.dateOfBirth = 'Traveller must be 120 or younger on the start date'

  if (!body.region) errors.region = 'Region is required'
  return errors
}

export async function createQuote(body: QuoteRequest, signal?: AbortSignal): Promise<Quote> {
  await delay(signal)
  const errors = validate(body)
  if (Object.keys(errors).length) throw validationError(errors)
  return toResponse(save({ ...body, travellerName: body.travellerName.trim() }, new Date()))
}

export async function getQuote(id: number, signal?: AbortSignal): Promise<Quote> {
  await delay(signal)
  return toResponse(find(id))
}

export async function purchaseQuote(id: number, signal?: AbortSignal): Promise<Quote> {
  await delay(signal)
  const stored = find(id)
  const current = toResponse(stored)
  if (current.status === 'BOUGHT') throw conflict('This quote has already been bought')
  if (current.status === 'CANCELLED') throw conflict('This quote was cancelled')
  if (current.status === 'EXPIRED') throw conflict(`This quote expired on ${current.expiresAt}`)
  purchase(stored, new Date())
  return toResponse(stored)
}

export async function cancelQuote(id: number, signal?: AbortSignal): Promise<Quote> {
  await delay(signal)
  const stored = find(id)
  if (stored.status === 'BOUGHT') throw conflict('A bought policy cannot be cancelled here')
  if (stored.status === 'CANCELLED') throw conflict('This quote is already cancelled')
  stored.status = 'CANCELLED'
  stored.decidedAt = new Date().toISOString()
  return toResponse(stored)
}

export async function listPolicies(signal?: AbortSignal): Promise<Quote[]> {
  await delay(signal)
  return [...store.values()]
    .filter((q) => q.status === 'BOUGHT')
    .sort((a, b) => (b.decidedAt ?? '').localeCompare(a.decidedAt ?? ''))
    .map((q) => toResponse(q))
}
