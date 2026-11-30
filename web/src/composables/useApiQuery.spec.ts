import { effectScope, nextTick, ref } from 'vue'
import { describe, expect, it } from 'vitest'
import { useApiQuery } from './useApiQuery'

describe('useApiQuery', () => {
  it('keeps the newest result when a superseded request resolves late', async () => {
    const filter = ref('old')
    const pending: Record<string, (value: string) => void> = {}
    const fetcher = () =>
      new Promise<string>((resolve) => {
        pending[filter.value] = resolve
      })

    const scope = effectScope()
    const query = scope.run(() => useApiQuery(fetcher, filter))!

    filter.value = 'new'
    await nextTick()
    pending.new!('new result')
    pending.old!('old result')
    await new Promise((r) => setTimeout(r))

    expect(query.data.value).toBe('new result')
    expect(query.loading.value).toBe(false)
    scope.stop()
  })
})
