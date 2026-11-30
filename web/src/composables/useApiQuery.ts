import { onScopeDispose, ref, shallowRef, watch, type WatchSource } from 'vue'

/**
 * Runs `fetcher` now and again whenever `source` changes, aborting the request it replaces.
 * Superseded requests are cancelled (not just ignored), and the last one is aborted on unmount.
 */
export function useApiQuery<T>(fetcher: (signal: AbortSignal) => Promise<T>, source?: WatchSource) {
  const data = shallowRef<T>()
  const error = shallowRef<unknown>(null)
  const loading = ref(false)
  let controller: AbortController | undefined

  async function run() {
    controller?.abort()
    controller = new AbortController()
    const { signal } = controller

    loading.value = true
    error.value = null
    try {
      const result = await fetcher(signal)
      if (!signal.aborted) data.value = result
    } catch (e) {
      if (!signal.aborted) error.value = e
    } finally {
      if (!signal.aborted) loading.value = false
    }
  }

  if (source) {
    watch(source, run, { immediate: true })
  } else {
    void run()
  }
  onScopeDispose(() => controller?.abort())

  return { data, error, loading, reload: run }
}
