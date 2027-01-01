import { potOf, type MyEqubSummary } from '../api.ts'
import { date, daysUntil, money } from '../format.ts'
import CountUp from './CountUp.tsx'
import EqubProgress from './EqubProgress.tsx'

// Inside the navy band: how much the member receives next, and when.
export default function NextPayout({ equbs }: { equbs: MyEqubSummary[] }) {
  const next = findNextPayout(equbs)
  if (!next) {
    return <p>No payout is planned. You get a turn and a date when an equb you joined starts.</p>
  }

  const days = daysUntil(next.payoutDueDate!)
  return (
    <>
      <div>
        <p>Your next payout</p>
        <p className="hero-amount">
          <CountUp value={potOf(next)} format={money} />
        </p>
        <div className="countdown">
          <strong>
            <CountUp value={Math.abs(days)} />
          </strong>
          <p>
            {Math.abs(days) === 1 ? 'day' : 'days'} {days < 0 ? 'late' : 'to go'}
            <b>{date(next.payoutDueDate!)}</b>
          </p>
        </div>
      </div>
      <figure>
        <EqubProgress summary={next} highlighted={next.payoutTurn} />
        <figcaption>
          <b>{next.equb.name}</b>
          Your turn is {next.payoutTurn} of {next.memberCount}
        </figcaption>
      </figure>
    </>
  )
}

// Turn 3 is paid in round 3, so a turn is still to come while it is higher than the paid rounds.
function findNextPayout(equbs: MyEqubSummary[]) {
  return equbs
    .filter((mine) => mine.equb.status === 'ACTIVE' && mine.payoutTurn! > mine.paidRounds)
    .sort((a, b) => a.payoutDueDate!.localeCompare(b.payoutDueDate!))[0]
}
