<script setup lang="ts">
import { computed } from 'vue'
import { ApiError } from '@/api/http'

const props = withDefaults(
  defineProps<{
    loading: boolean
    error?: unknown
    empty?: boolean
    emptyText?: string
  }>(),
  { empty: false, emptyText: 'Nothing here yet.' },
)

const emit = defineEmits<{ retry: [] }>()

const message = computed(() =>
  props.error instanceof Error ? props.error.message : 'Something went wrong',
)
const requestId = computed(() =>
  props.error instanceof ApiError ? props.error.requestId : undefined,
)
</script>

<template>
  <p v-if="loading" class="state" aria-live="polite">Loading…</p>
  <div v-else-if="error" class="state state--error" role="alert">
    <p>{{ message }}</p>
    <p v-if="requestId" class="state__ref">Reference: {{ requestId }}</p>
    <button type="button" @click="emit('retry')">Try again</button>
  </div>
  <p v-else-if="empty" class="state">{{ emptyText }}</p>
  <slot v-else />
</template>

<style scoped>
.state {
  padding: 1.5rem;
  text-align: center;
  color: var(--color-muted);
}

.state--error {
  display: grid;
  gap: 0.5rem;
  justify-items: center;
  color: var(--color-danger);
}

.state__ref {
  font-size: 0.8rem;
  color: var(--color-muted);
}
</style>
