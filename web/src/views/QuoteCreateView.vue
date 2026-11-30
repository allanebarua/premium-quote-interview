<script setup lang="ts">
import { computed, onBeforeUnmount, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ApiError } from '@/api/http'
import { REGIONS, createQuote, type QuoteRequest, type Region } from '@/api/quotes'
import FormField from '@/components/FormField.vue'
import { addDays, formatMoney, todayInNairobi, tripDays } from '@/dates'

const route = useRoute()
const router = useRouter()

function queryString(key: string): string {
  const value = route.query[key]
  return typeof value === 'string' ? value : ''
}

/** Prefilled from the query string when the traveller asks for a new quote from an old one. */
const form = reactive({
  travellerName: queryString('travellerName'),
  dateOfBirth: queryString('dateOfBirth'),
  startDate: queryString('startDate'),
  endDate: queryString('endDate'),
  region: (REGIONS.some((r) => r.value === route.query.region) ? route.query.region : '') as
    Region | '',
})

const today = todayInNairobi()
const yesterday = addDays(today, -1)
const minEndDate = computed(() => (form.startDate ? addDays(form.startDate, 1) : addDays(today, 1)))

const daysHint = computed(() => {
  if (!form.startDate || !form.endDate || form.endDate <= form.startDate) return undefined
  return `${tripDays(form.startDate, form.endDate)} days, counting both start and end dates`
})

const submitting = ref(false)
const fieldErrors = ref<Record<string, string>>({})
const formError = ref('')
let controller: AbortController | undefined
onBeforeUnmount(() => controller?.abort())

async function submit() {
  submitting.value = true
  fieldErrors.value = {}
  formError.value = ''
  controller = new AbortController()
  try {
    const quote = await createQuote(form as QuoteRequest, controller.signal)
    await router.push({ name: 'quote-detail', params: { id: quote.id } })
  } catch (e) {
    if (controller.signal.aborted) return
    if (e instanceof ApiError) {
      fieldErrors.value = e.fieldErrors
      formError.value =
        Object.keys(e.fieldErrors).length > 0
          ? 'Please fix the highlighted fields.'
          : e.requestId
            ? `${e.message} (reference ${e.requestId})`
            : e.message
    } else {
      formError.value = "Couldn't reach the server. Check your connection and try again."
    }
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <form class="card stack" novalidate @submit.prevent="submit">
    <div>
      <h1>Get a travel quote</h1>
      <p class="muted">You'll see your price straight away. Quotes can be bought for 7 days.</p>
    </div>

    <FormField id="travellerName" label="Full name" :error="fieldErrors.travellerName">
      <template #default="{ describedBy }">
        <input
          id="travellerName"
          v-model="form.travellerName"
          autocomplete="name"
          maxlength="100"
          :aria-describedby="describedBy"
        />
      </template>
    </FormField>

    <FormField id="dateOfBirth" label="Date of birth" :error="fieldErrors.dateOfBirth">
      <template #default="{ describedBy }">
        <input
          id="dateOfBirth"
          v-model="form.dateOfBirth"
          type="date"
          autocomplete="bday"
          :max="yesterday"
          :aria-describedby="describedBy"
        />
      </template>
    </FormField>

    <div class="grid">
      <FormField id="startDate" label="Trip starts" :error="fieldErrors.startDate">
        <template #default="{ describedBy }">
          <input
            id="startDate"
            v-model="form.startDate"
            type="date"
            :min="today"
            :aria-describedby="describedBy"
          />
        </template>
      </FormField>
      <FormField id="endDate" label="Trip ends" :error="fieldErrors.endDate" :hint="daysHint">
        <template #default="{ describedBy }">
          <input
            id="endDate"
            v-model="form.endDate"
            type="date"
            :min="minEndDate"
            :aria-describedby="describedBy"
          />
        </template>
      </FormField>
    </div>

    <fieldset class="regions" :aria-describedby="fieldErrors.region ? 'region-error' : undefined">
      <legend>Where are you going?</legend>
      <label
        v-for="region in REGIONS"
        :key="region.value"
        class="region"
        :class="{ selected: form.region === region.value }"
      >
        <input v-model="form.region" type="radio" name="region" :value="region.value" />
        <span>
          {{ region.label }}
          <small>{{ formatMoney(region.dailyRate) }} / day</small>
        </span>
      </label>
      <p v-if="fieldErrors.region" id="region-error" class="field-error" role="alert">
        {{ fieldErrors.region }}
      </p>
    </fieldset>

    <p class="muted small">Travellers aged 65 or over on the start date pay 1.5× the daily rate.</p>

    <p v-if="formError" class="form-error" role="alert">{{ formError }}</p>

    <div>
      <button type="submit" :disabled="submitting">
        {{ submitting ? 'Getting quote…' : 'Get quote' }}
      </button>
    </div>
  </form>
</template>

<style scoped>
h1 {
  font-size: 1.4rem;
}

.muted {
  color: var(--color-muted);
}

.small {
  font-size: 0.85rem;
}

.regions {
  display: grid;
  gap: 0.5rem;
  grid-template-columns: 1fr;
  padding: 0;
  border: none;
}

@media (min-width: 640px) {
  .regions {
    grid-template-columns: repeat(3, 1fr);
  }
}

legend {
  margin-bottom: 0.35rem;
  font-size: 0.9rem;
  font-weight: 600;
}

.region {
  display: flex;
  align-items: flex-start;
  gap: 0.6rem;
  padding: 0.75rem;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  cursor: pointer;
}

.region input {
  width: auto;
  margin-top: 0.3rem;
}

.region.selected {
  border-color: var(--color-primary);
  box-shadow: 0 0 0 1px var(--color-primary);
}

.region small {
  display: block;
  color: var(--color-muted);
}

.field-error {
  grid-column: 1 / -1;
  color: var(--color-danger);
  font-size: 0.85rem;
}

.form-error {
  padding: 0.75rem;
  border-radius: var(--radius);
  background: #fee2e2;
  color: var(--color-danger);
  font-size: 0.9rem;
}
</style>
