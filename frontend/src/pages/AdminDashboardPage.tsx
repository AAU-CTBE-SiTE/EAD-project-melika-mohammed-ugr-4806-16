import { Link } from 'react-router'
import { countEqubs, EQUB_STATUSES, getActiveEqubs, potOf, type ActiveEqub } from '../api.ts'
import ActiveEqubRow from '../components/ActiveEqubRow.tsx'
import Attention from '../components/Attention.tsx'
import CountUp from '../components/CountUp.tsx'
import EqubProgress from '../components/EqubProgress.tsx'
import Hero from '../components/Hero.tsx'
import { EmptyState, ErrorMessage, LoadingCards } from '../components/States.tsx'
import StatusCard from '../components/StatusCard.tsx'
import { date, daysFromNow, money } from '../format.ts'
import { useLoad } from '../useLoad.ts'

// One request per status, plus the active equbs. They all run at the same time.
async function loadOverview() {
  const [counts, active] = await Promise.all([Promise.all(EQUB_STATUSES.map(countEqubs)), getActiveEqubs()])
  return { counts, active: active.sort(byDueDate) }
}

// Dates such as "2027-02-05" are in the right order when they are sorted as text.
function byDueDate(a: ActiveEqub, b: ActiveEqub) {
  return (a.currentRound?.dueDate ?? '').localeCompare(b.currentRound?.dueDate ?? '')
}

export default function AdminDashboardPage() {
  const { data, error, reload } = useLoad('overview', loadOverview)

  return (
    <>
      <title>Overview · Equb Manager</title>
      <Hero>{data && <ActivePots equbs={data.active} />}</Hero>

      {error && <ErrorMessage message={error} onRetry={reload} />}
      {!data && !error && <LoadingCards count={6} />}
      {data && (
        <>
          <h2>Needs your attention</h2>
          <Attention equbs={data.active} />

          <h2>Equbs by status</h2>
          <div className="count-grid">
            {EQUB_STATUSES.map((status, i) => (
              <StatusCard key={status} status={status} count={data.counts[i]} />
            ))}
          </div>

          <h2>Active equbs</h2>
          {data.active.length === 0 && (
            <EmptyState title="No equb is active">
              <p>An equb is listed here after it starts.</p>
            </EmptyState>
          )}
          <ul className="active-list">
            {data.active.map((active) => (
              <ActiveEqubRow key={active.equb.id} {...active} />
            ))}
          </ul>
        </>
      )}
    </>
  )
}

// Inside the navy band: all active pots together, and the equb that is due first.
function ActivePots({ equbs }: { equbs: ActiveEqub[] }) {
  const total = equbs.reduce((sum, { equb }) => sum + potOf(equb), 0)
  const next = equbs[0]
  const round = next?.currentRound

  return (
    <>
      <div>
        <p>Total of all active pots</p>
        <p className="hero-amount">
          <CountUp value={total} format={money} />
        </p>
        <p>
          {equbs.length} active {equbs.length === 1 ? 'equb' : 'equbs'}
        </p>
      </div>
      {round && (
        <figure>
          <EqubProgress equb={next.equb} highlighted={round.roundNo} />
          <figcaption>
            Due next
            <Link to={`/equbs/${next.equb.id}`}>{next.equb.name}</Link>
            {date(round.dueDate)}, {daysFromNow(round.dueDate)}
          </figcaption>
        </figure>
      )}
    </>
  )
}
