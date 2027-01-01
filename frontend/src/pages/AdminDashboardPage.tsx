import { Link } from 'react-router'
import { countEqubs, EQUB_STATUSES } from '../api.ts'
import { ErrorMessage, LoadingCards } from '../components/States.tsx'
import StatusLabel from '../components/StatusLabel.tsx'
import { useLoad } from '../useLoad.ts'

// One request per status. They run at the same time, and the order of the answers stays the same.
function loadCounts() {
  return Promise.all(EQUB_STATUSES.map(countEqubs))
}

export default function AdminDashboardPage() {
  const { data: counts, error, retry } = useLoad('counts', loadCounts)

  return (
    <>
      <title>Overview · Equb Manager</title>
      <h1>Overview</h1>
      <p className="lead">Equbs in each status. Choose one to see its list.</p>
      {error && <ErrorMessage message={error} onRetry={retry} />}
      {!counts && !error && <LoadingCards count={5} className="count-grid" />}
      {counts && (
        <div className="count-grid">
          {EQUB_STATUSES.map((status, i) => (
            <Link key={status} to={`/equbs?status=${status}`} className="card count-card">
              <strong>{counts[i]}</strong>
              <StatusLabel status={status} />
            </Link>
          ))}
        </div>
      )}
    </>
  )
}
