import { useState } from 'react'

export type Run = (failure: string, action: () => Promise<string>) => Promise<void>

// Runs something that changes data, such as "start" or "confirm".
// "action" returns the sentence that is shown when it worked.
// "failure" is the title when it did not, for example "The pot was not paid out".
// "afterwards" runs in both cases, so the page always shows the real state again.
export function useAction(afterwards: () => void) {
  const [busy, setBusy] = useState(false)
  const [success, setSuccess] = useState<string>()
  const [failed, setFailed] = useState<{ title: string; message: string }>()

  const run: Run = async (failure, action) => {
    setBusy(true)
    setSuccess(undefined)
    setFailed(undefined)
    try {
      setSuccess(await action())
    } catch (error) {
      setFailed({ title: failure, message: (error as Error).message })
    }
    setBusy(false)
    afterwards()
  }

  return { run, busy, success, failed }
}
