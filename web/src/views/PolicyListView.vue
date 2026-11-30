<script setup lang="ts">
import { computed } from 'vue'
import { listPolicies, regionLabel } from '@/api/quotes'
import AsyncState from '@/components/AsyncState.vue'
import { useApiQuery } from '@/composables/useApiQuery'
import { formatDate, formatMoney } from '@/dates'

const { data: policies, error, loading, reload } = useApiQuery((signal) => listPolicies(signal))

const isEmpty = computed(() => policies.value?.length === 0)
</script>

<template>
  <div class="stack">
    <div class="title-row">
      <h1>Bought policies</h1>
      <span v-if="policies" class="muted">
        {{ policies.length }} {{ policies.length === 1 ? 'policy' : 'policies' }}
      </span>
    </div>

    <AsyncState
      :loading="loading"
      :error="error"
      :empty="isEmpty"
      empty-text="No policies bought yet."
      @retry="reload"
    >
      <div class="card table-wrap">
        <table>
          <thead>
            <tr>
              <th>Policy</th>
              <th>Traveller</th>
              <th>Region</th>
              <th>Trip</th>
              <th class="num">Days</th>
              <th class="num">Premium</th>
              <th>Bought</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="policy in policies" :key="policy.id">
              <td>
                <RouterLink :to="{ name: 'quote-detail', params: { id: policy.id } }">
                  {{ policy.policyNumber }}
                </RouterLink>
              </td>
              <td>{{ policy.travellerName }}</td>
              <td>{{ regionLabel(policy.region) }}</td>
              <td>{{ formatDate(policy.startDate) }} – {{ formatDate(policy.endDate) }}</td>
              <td class="num">{{ policy.tripDays }}</td>
              <td class="num">{{ formatMoney(policy.premium, policy.currency) }}</td>
              <td>{{ policy.decidedAt ? formatDate(policy.decidedAt.slice(0, 10)) : '' }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </AsyncState>
    <p v-if="isEmpty" class="center"><RouterLink to="/">Get a quote</RouterLink></p>
  </div>
</template>

<style scoped>
h1 {
  font-size: 1.4rem;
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

.num {
  text-align: right;
  font-variant-numeric: tabular-nums;
}

.center {
  text-align: center;
}
</style>
