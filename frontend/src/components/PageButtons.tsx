import { ChevronLeft, ChevronRight } from 'lucide-react'

type Props = { page: number; totalPages: number; onChange: (page: number) => void }

// Here pages start at 1, as people count.
export default function PageButtons({ page, totalPages, onChange }: Props) {
  return (
    <nav className="page-buttons" aria-label="Pages">
      <button
        type="button"
        className="button secondary"
        disabled={page <= 1}
        onClick={() => onChange(Math.min(page - 1, totalPages))}
      >
        <ChevronLeft size={18} aria-hidden />
        Previous
      </button>
      <span aria-live="polite">
        Page {page} of {totalPages}
      </span>
      <button
        type="button"
        className="button secondary"
        disabled={page >= totalPages}
        onClick={() => onChange(page + 1)}
      >
        Next
        <ChevronRight size={18} aria-hidden />
      </button>
    </nav>
  )
}
