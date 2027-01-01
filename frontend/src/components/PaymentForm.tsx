import { useState, type FormEvent } from 'react'
import { ApiError, submitPayment, type PaymentToSend } from '../api.ts'
import { date, daysFromNow, money } from '../format.ts'
import PaymentLabel from './PaymentLabel.tsx'
import { ErrorMessage } from './States.tsx'
import TextField from './TextField.tsx'

type Props = { payment: PaymentToSend; onSent: (message: string) => void }

// Sends one payment. The amount is fixed, so the member writes only the reference.
// The same form sends a rejected payment again.
export default function PaymentForm({ payment: { equb, round, ownStatus }, onSent }: Props) {
  const [reference, setReference] = useState('')
  const [error, setError] = useState<ApiError>()
  const [sending, setSending] = useState(false)
  const rejected = ownStatus === 'REJECTED'

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setSending(true)
    setError(undefined)
    try {
      await submitPayment(equb.id, equb.contributionAmount, reference)
      onSent(`Your payment for ${equb.name} is sent. The organizer reviews it now.`)
    } catch (problem) {
      setError(problem as ApiError)
      setSending(false)
    }
  }

  return (
    <form className="card payment-form" onSubmit={handleSubmit} noValidate>
      <header>
        <h3>{equb.name}</h3>
        {rejected && <PaymentLabel status="REJECTED" />}
      </header>
      <p>
        <strong className="amount">{money(equb.contributionAmount)}</strong>
        <span className="soft">
          Round {round.roundNo}, due {date(round.dueDate)}, {daysFromNow(round.dueDate)}
        </span>
      </p>
      {rejected && <p>The organizer rejected your last payment. Check the reference and send it again.</p>}
      {error && <ErrorMessage title="The payment was not sent" message={error.fieldErrors.amount ?? error.message} />}
      <TextField
        label="Reference, such as the number on your receipt"
        name={`reference-${equb.id}`}
        autoComplete="off"
        value={reference}
        onChange={(event) => setReference(event.target.value)}
        error={error?.fieldErrors.reference}
      />
      <button className="button" disabled={sending}>
        {sending ? 'Sending…' : rejected ? 'Send again' : 'Send payment'}
      </button>
    </form>
  )
}
