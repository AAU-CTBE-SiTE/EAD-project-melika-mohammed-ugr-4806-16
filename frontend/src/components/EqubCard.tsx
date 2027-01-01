import { CircleCheck, Coins, UsersRound } from 'lucide-react'
import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { hasStarted, potOf, type Equb } from '../api.ts'
import { money } from '../format.ts'
import EqubProgress, { progressText } from './EqubProgress.tsx'
import StatusLabel from './StatusLabel.tsx'

// The class in styles.css that changes the colours of a card or of the big wheel. The other states look normal.
export const LOOKS: Partial<Record<Equb['status'], string>> = { COMPLETED: 'done', CANCELLED: 'quiet' }

type Props = { equb: Equb; myTurn?: number | null; children?: ReactNode }

// The link on the name covers the whole card, see .card-link in styles.css.
// "children" is an extra line at the bottom, such as the member's own turn.
export default function EqubCard({ equb, myTurn, children }: Props) {
  return (
    <article className={`card equb-card ${LOOKS[equb.status] ?? ''}`}>
      <header>
        <EqubProgress equb={equb} highlighted={myTurn} small />
        <div>
          <h3>
            <Link className="card-link" to={`/equbs/${equb.id}`}>
              {equb.name}
            </Link>
          </h3>
          <StatusLabel status={equb.status} />
        </div>
      </header>

      <p className="pot">
        <span>{hasStarted(equb) ? 'Pot' : 'Pot when full'}</span>
        <strong>{money(potOf(equb))}</strong>
      </p>

      <ul className="facts">
        <li>
          <Coins size={16} aria-hidden />
          {money(equb.contributionAmount)} every {equb.roundDays} days
        </li>
        <li>
          <UsersRound size={16} aria-hidden />
          {equb.memberCount} {equb.memberCount === 1 ? 'member' : 'members'}
        </li>
        <li>
          <CircleCheck size={16} aria-hidden />
          {progressText(equb)}
        </li>
      </ul>

      {children}
    </article>
  )
}
