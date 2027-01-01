import { CircleAlert } from 'lucide-react'
import type { ReactNode } from 'react'

// What a page shows when it has no data: still loading, nothing found, or an error.

// Grey boxes in the shape of the cards that are coming.
export function LoadingCards({ count, className = 'card-grid' }: { count: number; className?: string }) {
  return (
    <div className={className} role="status" aria-label="Loading">
      {Array.from({ length: count }, (_, i) => (
        <div key={i} className="card skeleton">
          <span />
          <span />
          <span />
        </div>
      ))}
    </div>
  )
}

export function EmptyState({ title, children }: { title: string; children: ReactNode }) {
  return (
    <div className="card empty">
      <h2>{title}</h2>
      {children}
    </div>
  )
}

// role="alert" makes a screen reader say the message at once.
export function ErrorMessage({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return (
    <div className="error-message" role="alert">
      <CircleAlert size={20} aria-hidden />
      <p>{message}</p>
      {onRetry && (
        <button type="button" className="button secondary" onClick={onRetry}>
          Try again
        </button>
      )}
    </div>
  )
}
