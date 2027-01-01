import { useEffect, useState } from 'react'

type Result<T> = { key: string; request: string; data?: T; error?: string }

// Loads data for a page. The first time, both data and error are empty while it loads.
// "key" names what is loaded. When it changes, the old data disappears and the new data loads.
// reload(), or a new "version", loads the same thing again and keeps the old data until the answer arrives.
export function useLoad<T>(key: string, load: () => Promise<T>, version = 0) {
  const [reloads, setReloads] = useState(0)
  const [result, setResult] = useState<Result<T>>()
  const request = `${key}#${reloads}#${version}`

  useEffect(() => {
    // If the user changes the filter quickly, an old answer may arrive last. It is then ignored.
    let ignore = false
    load()
      .then((data) => !ignore && setResult({ key, request, data }))
      .catch((error: Error) => !ignore && setResult({ key, request, error: error.message }))
    return () => {
      ignore = true
    }
  }, [request]) // "load" is a new function on each render, so the request name decides instead.

  // A result of another key is old, so it counts as "still loading".
  const current = result?.key === key ? result : undefined

  function reload() {
    if (current?.error) setResult(undefined) // "Try again" shows the loading state.
    setReloads((count) => count + 1)
  }

  return {
    data: current?.data,
    error: current?.error,
    loading: current?.request !== request,
    reload,
    reloads,
  }
}
