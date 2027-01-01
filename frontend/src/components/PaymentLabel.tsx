import type { RoundStatus } from '../api.ts'

const NAMES = {
  NOT_SUBMITTED: 'Not sent',
  SUBMITTED: 'Waiting for review',
  CONFIRMED: 'Confirmed',
  REJECTED: 'Rejected',
}

// The class "tone-rejected" sets the colours in styles.css.
export default function PaymentLabel({ status }: { status: NonNullable<RoundStatus['ownStatus']> }) {
  return <span className={`status tone-${status.toLowerCase()}`}>{NAMES[status]}</span>
}
