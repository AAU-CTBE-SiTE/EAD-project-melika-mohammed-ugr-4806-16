import { Ban, CircleCheckBig, DoorOpen, PencilLine, RefreshCw } from 'lucide-react'
import { Link } from 'react-router'
import type { EqubStatus } from '../api.ts'
import CountUp from './CountUp.tsx'
import { statusName, statusTone } from './StatusLabel.tsx'

const ICONS = {
  DRAFT: PencilLine,
  OPEN: DoorOpen,
  ACTIVE: RefreshCw,
  COMPLETED: CircleCheckBig,
  CANCELLED: Ban,
}

// The number of equbs in one status. It opens the list with this filter.
export default function StatusCard({ status, count }: { status: EqubStatus; count: number }) {
  const Icon = ICONS[status]
  return (
    <Link to={`/equbs?status=${status}`} className={`card count-card ${statusTone(status)}`}>
      <span className="icon-tile">
        <Icon size={22} aria-hidden />
      </span>
      <strong>
        <CountUp value={count} />
      </strong>
      <span>{statusName(status)}</span>
    </Link>
  )
}
