import { CircleCheck, Coins, UsersRound } from 'lucide-react'
import type { ReactNode } from 'react'
import { hasStarted, potOf, type EqubSummary } from '../api.ts'
import { money } from '../format.ts'
import EqubProgress, { progressText } from './EqubProgress.tsx'
import StatusLabel from './StatusLabel.tsx'

type Props = { summary: EqubSummary; myTurn?: number | null; children?: ReactNode }

// "children" is an extra line at the bottom, such as the member's own turn.
export default function EqubCard({ summary, myTurn, children }: Props) {
  const { equb, memberCount } = summary

  return (
    <article className={`card equb-card ${equb.status === 'CANCELLED' ? 'quiet' : ''}`}>
      <header>
        <EqubProgress summary={summary} highlighted={myTurn} small />
        <div>
          <h3>{equb.name}</h3>
          <StatusLabel status={equb.status} />
        </div>
      </header>

      <p className="pot">
        <span>{hasStarted(equb) ? 'Pot' : 'Pot when full'}</span>
        <strong>{money(potOf(summary))}</strong>
      </p>

      <ul className="facts">
        <li>
          <Coins size={16} aria-hidden />
          {money(equb.contributionAmount)} every {equb.roundDays} days
        </li>
        <li>
          <UsersRound size={16} aria-hidden />
          {memberCount} {memberCount === 1 ? 'member' : 'members'}
        </li>
        <li>
          <CircleCheck size={16} aria-hidden />
          {progressText(summary)}
        </li>
      </ul>

      {children}
    </article>
  )
}
