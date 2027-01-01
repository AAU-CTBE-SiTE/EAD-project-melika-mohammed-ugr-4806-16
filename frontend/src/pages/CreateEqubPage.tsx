import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router'
import { ApiError, createEqub } from '../api.ts'
import { ErrorMessage } from '../components/States.tsx'
import TextField from '../components/TextField.tsx'
import { money } from '../format.ts'

// An empty field is sent as null, and the backend then says that it must be filled in.
function toNumber(text: string) {
  return text === '' ? null : Number(text)
}

export default function CreateEqubPage() {
  const navigate = useNavigate()
  const [name, setName] = useState('')
  const [amount, setAmount] = useState('')
  const [memberLimit, setMemberLimit] = useState('')
  const [roundDays, setRoundDays] = useState('30')
  const [error, setError] = useState<ApiError>()
  const [sending, setSending] = useState(false)
  const pot = Number(amount) * Number(memberLimit)

  async function handleSubmit(event: FormEvent) {
    event.preventDefault()
    setSending(true)
    setError(undefined)
    try {
      const equb = await createEqub({
        name,
        contributionAmount: toNumber(amount),
        memberLimit: toNumber(memberLimit),
        roundDays: toNumber(roundDays),
      })
      // "replace", so the Back button does not open the filled form again.
      navigate(`/equbs/${equb.id}`, { replace: true })
    } catch (problem) {
      setError(problem as ApiError)
      setSending(false)
    }
  }

  return (
    <>
      <title>New equb · Equb Manager</title>
      <h1>New equb</h1>
      <form className="card wide-form" onSubmit={handleSubmit} noValidate>
        {error && <ErrorMessage title="The equb was not created" message={error.message} />}
        <TextField
          label="Name"
          name="name"
          autoComplete="off"
          value={name}
          onChange={(event) => setName(event.target.value)}
          error={error?.fieldErrors.name}
        />
        {/* These fields keep only digits. inputMode opens the number keyboard on a phone. */}
        <TextField
          label="Amount each member pays per round, in ETB"
          name="contributionAmount"
          inputMode="decimal"
          autoComplete="off"
          value={amount}
          onChange={(event) => setAmount(event.target.value.replace(/[^\d.]/g, ''))}
          error={error?.fieldErrors.contributionAmount}
        />
        <TextField
          label="Most members"
          name="memberLimit"
          inputMode="numeric"
          maxLength={4}
          autoComplete="off"
          value={memberLimit}
          onChange={(event) => setMemberLimit(event.target.value.replace(/\D/g, ''))}
          error={error?.fieldErrors.memberLimit}
        />
        <TextField
          label="Days in one round"
          name="roundDays"
          inputMode="numeric"
          maxLength={4}
          autoComplete="off"
          value={roundDays}
          onChange={(event) => setRoundDays(event.target.value.replace(/\D/g, ''))}
          error={error?.fieldErrors.roundDays}
        />
        {pot > 0 && (
          <p className="pot">
            <span>Pot when full</span>
            <strong>{money(pot)}</strong>
          </p>
        )}
        <div className="button-row">
          <button className="button" disabled={sending}>
            {sending ? 'Creating…' : 'Create equb'}
          </button>
          <Link className="button secondary" to="/equbs">
            Go back
          </Link>
        </div>
      </form>
    </>
  )
}
