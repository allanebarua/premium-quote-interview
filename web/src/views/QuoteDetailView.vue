<script setup lang="ts">
import { computed, onBeforeUnmount, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ApiError } from '@/api/http'
import {
  cancelQuote,
  getQuote,
  purchaseQuote,
  regionLabel,
  statusTone,
  type Quote,
} from '@/api/quotes'
import AsyncState from '@/components/AsyncState.vue'
import StatusBadge from '@/components/StatusBadge.vue'
import { useApiQuery } from '@/composables/useApiQuery'
import { formatDate, formatDateTime, formatMoney } from '@/dates'

const route = useRoute()
const id = computed(() => Number(route.params.id))

const {
  data: quote,
  error,
  loading,
  reload,
} = useApiQuery((signal) => getQuote(id.value, signal), id)

const notFound = computed(() => error.value instanceof ApiError && error.value.status === 404)

const breakdown = computed(() => {
  const q = quote.value
  if (!q) return ''
  const parts = [formatMoney(q.regionRate, q.currency), `${q.tripDays} days`]
  if (q.ageLoading > 1) parts.push(`${q.ageLoading} (age 65+)`)
  return parts.join(' × ')
})

const timeLeft = computed(() => {
  if (!quote.value) return ''
  const days = (new Date(quote.value.expiresAt).getTime() - Date.now()) / 86_400_000
  if (days < 1) return 'Less than a day left'
  const whole = Math.ceil(days)
  return `${whole} ${whole === 1 ? 'day' : 'days'} left`
})

const newQuoteLink = computed(() => {
  const q = quote.value
  if (!q) return { name: 'quote-create' }
  const { travellerName, dateOfBirth, startDate, endDate, region } = q
  return { name: 'quote-create', query: { travellerName, dateOfBirth, startDate, endDate, region } }
})

const acting = ref(false)
const actionError = ref('')
let controller: AbortController | undefined
onBeforeUnmount(() => controller?.abort())

async function act(action: (id: number, signal: AbortSignal) => Promise<Quote>) {
  acting.value = true
  actionError.value = ''
  controller = new AbortController()
  try {
    quote.value = await action(id.value, controller.signal)
  } catch (e) {
    if (controller.signal.aborted) return
    if (e instanceof ApiError) {
      actionError.value = e.requestId ? `${e.message} (reference ${e.requestId})` : e.message
      if (e.status === 409) void reload()
    } else {
      actionError.value = "Couldn't reach the server. Check your connection and try again."
    }
  } finally {
    acting.value = false
  }
}

function buy() {
  void act(purchaseQuote)
}

function cancel() {
  if (window.confirm('Cancel this quote? You can always get a new one.')) void act(cancelQuote)
}
</script>

<template>
  <section v-if="notFound" class="card stack">
    <h1>Quote not found</h1>
    <p>We couldn't find quote {{ id }}. <RouterLink to="/">Get a new quote</RouterLink></p>
  </section>

  <AsyncState v-else :loading="loading && !quote" :error="error" @retry="reload">
    <div v-if="quote" class="stack">
      <div class="title-row">
        <h1>{{ quote.status === 'BOUGHT' ? 'Your policy' : 'Your quote' }}</h1>
        <StatusBadge :status="quote.status" :tone="statusTone(quote.status)" />
      </div>

      <div v-if="quote.status === 'BOUGHT'" class="notice notice--success stack tight">
        <span>You're covered. Your policy number:</span>
        <span class="policy-no">{{ quote.policyNumber }}</span>
        <span>
          Bought {{ formatDateTime(quote.decidedAt!) }} · Paid
          {{ formatMoney(quote.premium, quote.currency) }}
        </span>
      </div>
      <div v-else-if="quote.status === 'EXPIRED'" class="notice notice--warning">
        This quote expired on <strong>{{ formatDateTime(quote.expiresAt) }}</strong>. Quotes can
        only be bought within 7 days of being created.
      </div>
      <div v-else-if="quote.status === 'CANCELLED'" class="notice notice--neutral">
        You cancelled this quote on {{ formatDateTime(quote.decidedAt!) }}. Nothing was charged.
      </div>

      <div class="card price">
        <p class="muted">{{ quote.status === 'BOUGHT' ? 'Premium paid' : 'Premium to pay' }}</p>
        <p class="amount">{{ formatMoney(quote.premium, quote.currency) }}</p>
        <p class="muted sum">{{ breakdown }}</p>
      </div>

      <div class="grid">
        <section class="card stack">
          <h2>Traveller</h2>
          <dl class="summary">
            <dt>Name</dt>
            <dd>{{ quote.travellerName }}</dd>
            <dt>Born</dt>
            <dd>{{ formatDate(quote.dateOfBirth) }}</dd>
            <dt>Age at start</dt>
            <dd>{{ quote.travellerAge }}</dd>
          </dl>
        </section>
        <section class="card stack">
          <h2>Trip</h2>
          <dl class="summary">
            <dt>Region</dt>
            <dd>{{ regionLabel(quote.region) }}</dd>
            <dt>Dates</dt>
            <dd>{{ formatDate(quote.startDate) }} – {{ formatDate(quote.endDate) }}</dd>
            <dt>Length</dt>
            <dd>{{ quote.tripDays }} days</dd>
          </dl>
        </section>
      </div>

      <p v-if="quote.status === 'QUOTED'" class="muted">
        Valid until <strong>{{ formatDateTime(quote.expiresAt) }}</strong> · {{ timeLeft }}
      </p>

      <p v-if="actionError" class="form-error" role="alert">{{ actionError }}</p>

      <div v-if="quote.status === 'QUOTED'" class="actions">
        <button type="button" :disabled="acting" @click="buy">
          {{ acting ? 'Working…' : `Buy for ${formatMoney(quote.premium, quote.currency)}` }}
        </button>
        <button type="button" class="secondary" :disabled="acting" @click="cancel">
          Cancel quote
        </button>
      </div>
      <div v-else-if="quote.status === 'EXPIRED'" class="actions">
        <RouterLink :to="newQuoteLink" class="button">Get a new quote</RouterLink>
        <button type="button" class="secondary" :disabled="acting" @click="cancel">
          Cancel quote
        </button>
      </div>
      <div v-else-if="quote.status === 'CANCELLED'" class="actions">
        <RouterLink :to="newQuoteLink" class="button">Get a new quote</RouterLink>
      </div>
      <p v-else><RouterLink :to="{ name: 'policies' }">View all policies</RouterLink></p>
    </div>
  </AsyncState>
</template>

<style scoped>
h1 {
  font-size: 1.4rem;
}

h2 {
  font-size: 1.05rem;
}

.muted {
  color: var(--color-muted);
}

.title-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 0.5rem;
}

.price {
  padding: 1.25rem var(--space);
  text-align: center;
}

.amount {
  font-size: 2rem;
  font-weight: 700;
  color: var(--color-primary-dark);
}

.sum {
  font-variant-numeric: tabular-nums;
}

.summary {
  display: grid;
  grid-template-columns: max-content 1fr;
  gap: 0.35rem 1rem;
}

.summary dt {
  color: var(--color-muted);
}

.notice {
  padding: 0.75rem var(--space);
  border-radius: var(--radius);
}

.tight {
  gap: 0.25rem;
}

.notice--success {
  background: #dcfce7;
  color: #166534;
}

.notice--warning {
  background: #fef3c7;
  color: #92400e;
}

.notice--neutral {
  background: #e5e7eb;
  color: #374151;
}

.policy-no {
  font-family: ui-monospace, monospace;
  font-size: 1.3rem;
  font-weight: 700;
}

.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem;
}

.actions > * {
  flex: 1 1 10rem;
}

.button {
  padding: 0.6rem 1.1rem;
  font-weight: 600;
  text-align: center;
  text-decoration: none;
  color: #fff;
  background: var(--color-primary);
  border-radius: var(--radius);
}

.button:hover {
  background: var(--color-primary-dark);
}

.form-error {
  padding: 0.75rem;
  border-radius: var(--radius);
  background: #fee2e2;
  color: var(--color-danger);
  font-size: 0.9rem;
}
</style>
