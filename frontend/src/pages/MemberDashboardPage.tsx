import { Link } from 'react-router'
import { getMyEqubs, type MyEqubSummary } from '../api.ts'
import EqubCard from '../components/EqubCard.tsx'
import Hero from '../components/Hero.tsx'
import NextPayout from '../components/NextPayout.tsx'
import { EmptyState, ErrorMessage, LoadingCards } from '../components/States.tsx'
import { date } from '../format.ts'
import { useLoad } from '../useLoad.ts'

export default function MemberDashboardPage() {
  const { data: equbs, error, retry } = useLoad('my-equbs', getMyEqubs)

  return (
    <>
      <title>Dashboard · Equb Manager</title>
      <Hero>{equbs && <NextPayout equbs={equbs} />}</Hero>

      {error && <ErrorMessage message={error} onRetry={retry} />}
      {!equbs && !error && <LoadingCards count={3} />}
      {equbs?.length === 0 && (
        <EmptyState title="You are not in an equb yet">
          <p>Look at the open equbs to find one with a free place.</p>
          <Link className="button" to="/equbs?status=OPEN">See open equbs</Link>
        </EmptyState>
      )}
      {equbs && equbs.length > 0 && (
        <>
          <h2>My equbs</h2>
          <div className="card-grid">
            {equbs.map((mine) => (
              <EqubCard key={mine.equb.id} summary={mine} myTurn={mine.payoutTurn}>
                <p className="turn">{turnText(mine)}</p>
              </EqubCard>
            ))}
          </div>
        </>
      )}
    </>
  )
}

function turnText({ equb, payoutTurn, payoutDueDate, paidRounds }: MyEqubSummary) {
  if (equb.status === 'CANCELLED') return 'This equb was cancelled'
  if (payoutTurn === null) return 'Your turn is set when the equb starts'
  if (payoutTurn <= paidRounds) return `You received the pot in round ${payoutTurn}`
  return `Your turn: ${payoutTurn}, on ${date(payoutDueDate!)}`
}
