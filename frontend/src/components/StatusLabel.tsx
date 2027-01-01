import type { EqubStatus } from '../api.ts'

// "ACTIVE" becomes "Active".
export function statusName(status: EqubStatus) {
  return status[0] + status.slice(1).toLowerCase()
}

// The class "tone-active" sets the two colours of this status in styles.css.
export function statusTone(status: EqubStatus) {
  return `tone-${status.toLowerCase()}`
}

export default function StatusLabel({ status }: { status: EqubStatus }) {
  return <span className={`status ${statusTone(status)}`}>{statusName(status)}</span>
}
