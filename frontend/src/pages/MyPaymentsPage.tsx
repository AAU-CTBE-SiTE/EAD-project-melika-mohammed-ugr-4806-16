import { useState } from 'react'
import { getPaymentsToSend } from '../api.ts'
import PaymentForm from '../components/PaymentForm.tsx'
import PaymentList from '../components/PaymentList.tsx'
import { ActionMessage, ErrorMessage, LoadingCards } from '../components/States.tsx'
import { useLoad } from '../useLoad.ts'

const FILTERS = [
  { value: null, label: 'All' },
  { value: 'SUBMITTED' as const, label: 'Waiting for review' },
  { value: 'CONFIRMED' as const, label: 'Confirmed' },
  { value: 'REJECTED' as const, label: 'Rejected' },
]

export default function MyPaymentsPage() {
  const { data: toSend, error, reload, reloads } = useLoad('payments-to-send', getPaymentsToSend)
  const [sent, setSent] = useState<string>()

  return (
    <>
      <title>My payments · Equb Manager</title>
      <h1>My payments</h1>
      <ActionMessage success={sent} />

      <h2>To pay now</h2>
      {error && <ErrorMessage title="Your open payments cannot be shown" message={error} onRetry={reload} />}
      {!toSend && !error && <LoadingCards count={3} />}
      {toSend?.length === 0 && <p className="soft">You have nothing to pay now.</p>}
      {toSend && toSend.length > 0 && (
        <div className="card-grid">
          {toSend.map((payment) => (
            <PaymentForm
              // A new round or a rejection gives a new, empty form.
              key={`${payment.equb.id} ${payment.round.roundNo} ${payment.ownStatus}`}
              payment={payment}
              onSent={(message) => {
                setSent(message)
                reload()
              }}
            />
          ))}
        </div>
      )}

      <h2>All my payments</h2>
      <PaymentList filters={FILTERS} version={reloads} />
    </>
  )
}
