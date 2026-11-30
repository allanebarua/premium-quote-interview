<script setup lang="ts">
withDefaults(
  defineProps<{
    id: string
    label: string
    error?: string
    hint?: string
  }>(),
  { error: undefined, hint: undefined },
)
</script>

<template>
  <div class="field" :class="{ 'field--invalid': error }">
    <label :for="id">{{ label }}</label>
    <slot :described-by="error ? `${id}-error` : hint ? `${id}-hint` : undefined" />
    <p v-if="error" :id="`${id}-error`" class="field__error" role="alert">{{ error }}</p>
    <p v-else-if="hint" :id="`${id}-hint`" class="field__hint">{{ hint }}</p>
  </div>
</template>

<style scoped>
.field {
  display: grid;
  gap: 0.35rem;
}

label {
  font-weight: 600;
  font-size: 0.9rem;
}

.field--invalid :slotted(input),
.field--invalid :slotted(select),
.field--invalid :slotted(textarea) {
  border-color: var(--color-danger);
}

.field__error {
  color: var(--color-danger);
  font-size: 0.85rem;
}

.field__hint {
  color: var(--color-muted);
  font-size: 0.85rem;
}
</style>
