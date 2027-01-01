import type { MyEqubSummary } from '../api.ts'
import { date, daysFromNow, money } from '../format.ts'
import EqubWheel from './EqubWheel.tsx'

// The member's next payout: how much, when, and which turn.
export default function PayoutCard({ equbs }: { equbs: MyEqubSummary[] }) {
  const next = findNextPayout(equbs)

  if (!next) {
    return (
      <section className="card no-payout">
        <h2>No payout planned</h2>
        <p>You get a turn and a date when an equb you joined starts.</p>
      </section>
    )
  }

  const { equb, memberCount, paidRounds, payoutTurn, payoutDueDate } = next
  return (
    <section className="payout-card">
      <div>
        <h2>Your next payout</h2>
        <p className="payout-amount">{money(equb.contributionAmount * memberCount)}</p>
        <p className="payout-date">
          <strong>{date(payoutDueDate!)}</strong>, {daysFromNow(payoutDueDate!)}
        </p>
        <p>
          Turn {payoutTurn} of {memberCount} in {equb.name}
        </p>
      </div>
      <EqubWheel
        seats={memberCount}
        paid={paidRounds}
        mine={payoutTurn!}
        label={`${paidRounds} of ${memberCount} rounds paid out. Your turn is number ${payoutTurn}.`}
      />
    </section>
  )
}

// Turn 3 is paid in round 3, so a turn is still to come while it is higher than the paid rounds.
function findNextPayout(equbs: MyEqubSummary[]) {
  return equbs
    .filter((mine) => mine.equb.status === 'ACTIVE' && mine.payoutTurn! > mine.paidRounds)
    .sort((a, b) => a.payoutDueDate!.localeCompare(b.payoutDueDate!))[0]
}
