import { useEffect, useState } from 'react'

type Result<T> = { key: string; data?: T; error?: string }

// Loads data for a page. While it loads, both data and error are empty.
// "key" names what is loaded. When it changes, the hook loads again.
export function useLoad<T>(key: string, load: () => Promise<T>) {
  const [attempt, setAttempt] = useState(0)
  const [result, setResult] = useState<Result<T>>()
  const currentKey = `${key}#${attempt}`

  useEffect(() => {
    // If the user changes the filter quickly, an old answer may arrive last. It is then ignored.
    let ignore = false
    load()
      .then((data) => !ignore && setResult({ key: currentKey, data }))
      .catch((error: Error) => !ignore && setResult({ key: currentKey, error: error.message }))
    return () => {
      ignore = true
    }
  }, [currentKey]) // "load" is a new function on each render, so the key decides instead.

  // A result of another key is old, so it counts as "still loading".
  const current = result?.key === currentKey ? result : undefined
  return {
    data: current?.data,
    error: current?.error,
    retry: () => setAttempt(attempt + 1),
  }
}
