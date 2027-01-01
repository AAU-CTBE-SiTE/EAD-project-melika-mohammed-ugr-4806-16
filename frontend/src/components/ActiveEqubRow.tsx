import { potOf, type EqubSummary } from '../api.ts'
import { date, daysFromNow, money } from '../format.ts'
import EqubProgress, { progressText } from './EqubProgress.tsx'

// One line in the ADMIN's list of active equbs.
export default function ActiveEqubRow({ summary }: { summary: EqubSummary }) {
  const { equb, currentRound } = summary
  return (
    <li className="card active-row">
      <EqubProgress summary={summary} highlighted={currentRound?.roundNo} small />
      <div>
        <h3>{equb.name}</h3>
        <p>{progressText(summary)}</p>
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
      <p className="pot-chip">Pot {money(potOf(summary))}</p>
    </li>
  )
}
