import { useEffect, useState } from 'react'

type Props = { value: number; format?: (value: number) => string }

const DURATION = 900 // milliseconds

// Counts from 0 to the value once, when it appears on the page.
export default function CountUp({ value, format = String }: Props) {
  const lessMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  const [shown, setShown] = useState(lessMotion ? value : 0)

  useEffect(() => {
    if (lessMotion) {
      setShown(value)
      return
    }
    const start = performance.now()
    let frame = requestAnimationFrame(function step(now) {
      const progress = Math.min(Math.max((now - start) / DURATION, 0), 1)
      const eased = 1 - (1 - progress) ** 3 // fast at first, slow at the end
      setShown(progress === 1 ? value : Math.floor(value * eased))
      if (progress < 1) frame = requestAnimationFrame(step)
    })
    return () => cancelAnimationFrame(frame)
  }, [value, lessMotion])

  // A screen reader gets only the final number.
  return (
    <>
      <span aria-hidden>{format(shown)}</span>
      <span className="sr-only">{format(value)}</span>
    </>
  )
}
