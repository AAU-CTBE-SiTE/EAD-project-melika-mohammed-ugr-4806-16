import { useSearchParams } from 'react-router'
import { EQUB_STATUSES, getEqubs, type EqubStatus } from '../api.ts'
import EqubCard from '../components/EqubCard.tsx'
import PageButtons from '../components/PageButtons.tsx'
import { EmptyState, ErrorMessage, LoadingCards } from '../components/States.tsx'
import { statusName } from '../components/StatusLabel.tsx'
import { useLoad } from '../useLoad.ts'

const PAGE_SIZE = 6

export default function EqubListPage() {
  // The filter and the page are in the address, so refresh and the Back button keep them.
  const [params, setParams] = useSearchParams()
  const status = params.get('status') as EqubStatus | null
  const page = Math.max(1, Math.floor(Number(params.get('page'))) || 1)

  const { data, error, retry } = useLoad(`${status} ${page}`, () => getEqubs(status, page - 1, PAGE_SIZE))

  // A new filter always starts at page 1.
  function show(newStatus: EqubStatus | null, newPage = 1) {
    setParams({
      ...(newStatus && { status: newStatus }),
      ...(newPage > 1 && { page: String(newPage) }),
    })
  }

  return (
    <>
      <title>Equbs · Equb Manager</title>
      <h1>Equbs</h1>
      <div className="filter" role="group" aria-label="Filter by status">
        {[null, ...EQUB_STATUSES].map((option) => (
          <button key={option} type="button" aria-pressed={option === status} onClick={() => show(option)}>
            {option ? statusName(option) : 'All'}
          </button>
        ))}
      </div>

      {error && <ErrorMessage message={error} onRetry={retry} />}
      {!data && !error && <LoadingCards count={PAGE_SIZE} />}
      {data?.content.length === 0 && (
        <EmptyState title="No equbs here">
          <p>{status ? 'No equb has this status. Choose another filter.' : 'There are no equbs on this page.'}</p>
        </EmptyState>
      )}
      {data && (
        <div className="card-grid">
          {data.content.map((summary) => (
            <EqubCard key={summary.equb.id} summary={summary} />
          ))}
        </div>
      )}
      {data && data.totalPages > 1 && (
        <PageButtons page={page} totalPages={data.totalPages} onChange={(newPage) => show(status, newPage)} />
      )}
    </>
  )
}
