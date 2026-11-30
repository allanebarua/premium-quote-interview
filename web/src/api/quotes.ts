import * as mock from './quotes.mock'

export type Region = 'AFRICA' | 'EUROPE' | 'WORLDWIDE'

export type QuoteStatus = 'QUOTED' | 'BOUGHT' | 'CANCELLED' | 'EXPIRED'

export interface QuoteRequest {
  travellerName: string
  dateOfBirth: string
  startDate: string
  endDate: string
  region: Region
}

/** A quote as the API returns it; see docs/contract.md for which fields are derived. */
export interface Quote extends QuoteRequest {
  id: number
  regionRate: number
  tripDays: number
  travellerAge: number
  ageLoading: number
  premium: number
  currency: string
  status: QuoteStatus
  createdAt: string
  expiresAt: string
  decidedAt: string | null
  policyNumber: string | null
}

/** Daily rates for showing on the form; the server's rate on the quote is what gets charged. */
export const REGIONS: { value: Region; label: string; dailyRate: number }[] = [
  { value: 'AFRICA', label: 'Africa', dailyRate: 150 },
  { value: 'EUROPE', label: 'Europe', dailyRate: 350 },
  { value: 'WORLDWIDE', label: 'Worldwide', dailyRate: 600 },
]

export function regionLabel(region: Region): string {
  return REGIONS.find((r) => r.value === region)?.label ?? region
}

export function createQuote(body: QuoteRequest, signal?: AbortSignal): Promise<Quote> {
  return mock.createQuote(body, signal)
}

export function getQuote(id: number, signal?: AbortSignal): Promise<Quote> {
  return mock.getQuote(id, signal)
}

export function purchaseQuote(id: number, signal?: AbortSignal): Promise<Quote> {
  return mock.purchaseQuote(id, signal)
}

export function cancelQuote(id: number, signal?: AbortSignal): Promise<Quote> {
  return mock.cancelQuote(id, signal)
}

export function listPolicies(signal?: AbortSignal): Promise<Quote[]> {
  return mock.listPolicies(signal)
}

export function statusTone(status: QuoteStatus): 'info' | 'success' | 'warning' | 'neutral' {
  return ({ QUOTED: 'info', BOUGHT: 'success', EXPIRED: 'warning', CANCELLED: 'neutral' } as const)[
    status
  ]
}
