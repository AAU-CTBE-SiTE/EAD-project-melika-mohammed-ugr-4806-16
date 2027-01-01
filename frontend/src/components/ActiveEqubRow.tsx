import { Link } from 'react-router'
import { potOf, type ActiveEqub } from '../api.ts'
import { date, daysFromNow, money } from '../format.ts'
import EqubProgress, { progressText } from './EqubProgress.tsx'

// One line in the ADMIN's list of active equbs.
export default function ActiveEqubRow({ equb, currentRound }: ActiveEqub) {
  return (
    <li className="card active-row">
      <EqubProgress equb={equb} highlighted={currentRound?.roundNo} small />
      <div>
        <h3>
          <Link className="card-link" to={`/equbs/${equb.id}`}>
            {equb.name}
          </Link>
        </h3>
        <p>{progressText(equb)}</p>
      </div>
      {currentRound && (
        <>
          <div>
            <p>Next recipient</p>
            <strong>{currentRound.recipient.username}</strong>
          </div>
          <div>
            <p>Due {daysFromNow(currentRound.dueDate)}</p>
            <strong>{date(currentRound.dueDate)}</strong>
          </div>
        </>
      )}
      <p className="pot-chip">Pot {money(potOf(equb))}</p>
    </li>
  )
}
