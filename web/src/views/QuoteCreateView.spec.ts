import { describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import { ApiError } from '@/api/http'
import QuoteCreateView from './QuoteCreateView.vue'

const createQuote = vi.hoisted(() => vi.fn())
vi.mock('@/api/quotes', async (importOriginal) => ({
  ...(await importOriginal<typeof import('@/api/quotes')>()),
  createQuote,
}))

function mountView() {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: QuoteCreateView },
      { path: '/quotes/:id', name: 'quote-detail', component: { template: '<p>detail</p>' } },
    ],
  })
  return { router, wrapper: mount(QuoteCreateView, { global: { plugins: [router] } }) }
}

describe('QuoteCreateView', () => {
  it('shows field errors from the API under the matching inputs', async () => {
    createQuote.mockRejectedValue(
      new ApiError(400, {
        status: 400,
        detail: 'Validation failed',
        errors: { endDate: 'End date must be after the start date' },
      }),
    )
    const { wrapper } = mountView()

    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(wrapper.get('#endDate-error').text()).toBe('End date must be after the start date')
    expect(wrapper.text()).toContain('Please fix the highlighted fields.')
  })

  it('opens the new quote after a successful submit', async () => {
    createQuote.mockResolvedValue({ id: 7 })
    const { wrapper, router } = mountView()

    await wrapper.get('#travellerName').setValue('Wanjiru Kamau')
    await wrapper.get('input[value="EUROPE"]').setValue(true)
    await wrapper.get('form').trigger('submit')
    await flushPromises()

    expect(createQuote.mock.calls.at(-1)![0]).toMatchObject({
      travellerName: 'Wanjiru Kamau',
      region: 'EUROPE',
    })
    expect(router.currentRoute.value.path).toBe('/quotes/7')
  })
})
