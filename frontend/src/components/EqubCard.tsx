import { UsersRound } from 'lucide-react'
import type { ReactNode } from 'react'
import { hasStarted, type EqubSummary } from '../api.ts'
import { money } from '../format.ts'
import ProgressBar from './ProgressBar.tsx'
import StatusLabel from './StatusLabel.tsx'

type Props = { summary: EqubSummary; children?: ReactNode }

// "children" is an extra line at the bottom, such as the member's own turn.
export default function EqubCard({ summary, children }: Props) {
  const { equb, memberCount, paidRounds } = summary
  const started = hasStarted(equb)
  // After the start nobody can join, so the pot is fixed. Before, this is the pot of a full equb.
  const potMembers = started ? memberCount : equb.memberLimit

  return (
    <article className="card equb-card">
      <header>
        <h3>{equb.name}</h3>
        <StatusLabel status={equb.status} />
      </header>

      <p className="amount">
        {money(equb.contributionAmount)}
        <small>every {equb.roundDays} days</small>
      </p>

      <p className="facts">
        <span>
          <UsersRound size={16} aria-hidden />
          {memberCount} {memberCount === 1 ? 'member' : 'members'}
        </span>
        <span className="pot">
          {started ? 'Pot' : 'Full pot'} {money(equb.contributionAmount * potMembers)}
        </span>
      </p>

      {/* One round per member, so the number of members is also the number of rounds. */}
      {started ? (
        <ProgressBar label={`${paidRounds} of ${memberCount} rounds paid out`} value={paidRounds} max={memberCount} />
      ) : (
        <ProgressBar label={`${memberCount} of ${equb.memberLimit} places taken`} value={memberCount} max={equb.memberLimit} />
      )}

      {children}
    </article>
  )
}
