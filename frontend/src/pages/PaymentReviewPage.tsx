import { useState } from 'react'
import { decidePayment, type NamedPayment } from '../api.ts'
import PaymentList from '../components/PaymentList.tsx'
import { ActionMessage } from '../components/States.tsx'
import { money } from '../format.ts'
import { useAction } from '../useAction.ts'

// Submitted payments are the first filter, so they are shown first.
const FILTERS = [
  { value: 'SUBMITTED' as const, label: 'Waiting for review' },
  { value: 'CONFIRMED' as const, label: 'Confirmed' },
  { value: 'REJECTED' as const, label: 'Rejected' },
]

export default function PaymentReviewPage() {
  const [version, setVersion] = useState(0)
  const { run, busy, success, failed } = useAction(() => setVersion((count) => count + 1))

  function confirm(payment: NamedPayment) {
    return run('The payment was not confirmed', async () => {
      await decidePayment(payment.id, 'confirm')
      return `Confirmed: ${payment.username} paid ${money(payment.amount)} for ${payment.equbName}.`
    })
  }

  function reject(payment: NamedPayment) {
    return run('The payment was not rejected', async () => {
      await decidePayment(payment.id, 'reject')
      return `Rejected: ${payment.username} can send the payment for ${payment.equbName} again.`
    })
  }

  return (
    <>
      <title>Payment review · Equb Manager</title>
      <h1>Payment review</h1>
      <ActionMessage success={success} failed={failed} />
      <PaymentList
        filters={FILTERS}
        version={version}
        showMember
        buttons={(payment) =>
          payment.status === 'SUBMITTED' && (
            <div className="button-row">
              <button type="button" className="button" disabled={busy} onClick={() => confirm(payment)}>
                Confirm
              </button>
              <button type="button" className="button secondary" disabled={busy} onClick={() => reject(payment)}>
                Reject
              </button>
            </div>
          )
        }
      />
    </>
  )
}
