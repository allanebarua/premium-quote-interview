import { describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import type { Quote } from '@/api/quotes'
import QuoteDetailView from './QuoteDetailView.vue'

const getQuote = vi.hoisted(() => vi.fn())
vi.mock('@/api/quotes', async (importOriginal) => ({
  ...(await importOriginal<typeof import('@/api/quotes')>()),
  getQuote,
}))

const base: Quote = {
  id: 1,
  travellerName: 'Wanjiru Kamau',
  dateOfBirth: '1958-03-14',
  startDate: '2026-12-10',
  endDate: '2026-12-19',
  region: 'EUROPE',
  regionRate: 350,
  tripDays: 10,
  travellerAge: 68,
  ageLoading: 1.5,
  premium: 5250,
  currency: 'KES',
  status: 'QUOTED',
  createdAt: '2026-11-30T09:00:00Z',
  expiresAt: '2026-12-07T09:00:00Z',
  decidedAt: null,
  policyNumber: null,
}

async function mountWith(quote: Quote) {
  getQuote.mockResolvedValue(quote)
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', name: 'quote-create', component: { template: '<p />' } },
      { path: '/quotes/:id', name: 'quote-detail', component: QuoteDetailView },
      { path: '/policies', name: 'policies', component: { template: '<p />' } },
    ],
  })
  await router.push('/quotes/1')
  const wrapper = mount(QuoteDetailView, { global: { plugins: [router] } })
  await flushPromises()
  return wrapper
}

describe('QuoteDetailView', () => {
  it('shows the premium sum with the 65+ loading and offers buy and cancel', async () => {
    const wrapper = await mountWith(base)

    expect(wrapper.text()).toContain('KES 350.00 × 10 days × 1.5 (age 65+)')
    expect(wrapper.text()).toContain('Buy for KES 5,250.00')
    expect(wrapper.text()).toContain('Cancel quote')
  })

  it('leaves out the loading for travellers under 65', async () => {
    const wrapper = await mountWith({ ...base, travellerAge: 40, ageLoading: 1, premium: 3500 })

    expect(wrapper.text()).toContain('KES 350.00 × 10 days')
    expect(wrapper.text()).not.toContain('1.5')
  })

  it('offers no buy button once the quote has expired', async () => {
    const wrapper = await mountWith({ ...base, status: 'EXPIRED' })

    expect(wrapper.text()).toContain('expired on')
    expect(wrapper.text()).not.toContain('Buy for')
    expect(wrapper.text()).toContain('Get a new quote')
  })

  it('shows the policy number when bought', async () => {
    const wrapper = await mountWith({
      ...base,
      status: 'BOUGHT',
      decidedAt: '2026-11-30T10:00:00Z',
      policyNumber: 'TRV-2026-1',
    })

    expect(wrapper.text()).toContain('TRV-2026-1')
    expect(wrapper.find('button').exists()).toBe(false)
  })
})
