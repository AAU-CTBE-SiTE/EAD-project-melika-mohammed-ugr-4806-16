import type { EqubStatus } from '../api.ts'

// "ACTIVE" becomes "Active".
export function statusName(status: EqubStatus) {
  return status[0] + status.slice(1).toLowerCase()
}

export default function StatusLabel({ status }: { status: EqubStatus }) {
  return <span className={`status status-${status.toLowerCase()}`}>{statusName(status)}</span>
}
