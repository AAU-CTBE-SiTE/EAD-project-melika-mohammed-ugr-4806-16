import { Plus } from 'lucide-react'
import { Link } from 'react-router'
import { EQUB_STATUSES, getEqubs, type EqubStatus } from '../api.ts'
import EqubCard from '../components/EqubCard.tsx'
import PageButtons from '../components/PageButtons.tsx'
import { EmptyState, ErrorMessage, LoadingCards } from '../components/States.tsx'
import StatusFilter from '../components/StatusFilter.tsx'
import { statusName } from '../components/StatusLabel.tsx'
import { getUser } from '../session.ts'
import { useListParams } from '../useListParams.ts'
import { useLoad } from '../useLoad.ts'

const PAGE_SIZE = 6
const FILTERS = [
  { value: null, label: 'All' },
  ...EQUB_STATUSES.map((status) => ({ value: status, label: statusName(status) })),
]

export default function EqubListPage() {
  const { status, page, show } = useListParams<EqubStatus>()
  const { data, error, reload } = useLoad(`${status} ${page}`, () => getEqubs(status, page - 1, PAGE_SIZE))

  return (
    <>
      <title>Equbs · Equb Manager</title>
      <div className="page-head">
        <h1>Equbs</h1>
        {getUser()?.role === 'ADMIN' && (
          <Link className="button" to="/equbs/new">
            <Plus size={18} aria-hidden />
            New equb
          </Link>
        )}
      </div>
      <StatusFilter options={FILTERS} current={status} onChange={(newStatus) => show(newStatus)} />

      {error && <ErrorMessage message={error} onRetry={reload} />}
      {!data && !error && <LoadingCards count={PAGE_SIZE} />}
      {data?.content.length === 0 && (
        <EmptyState title="No equbs here">
          <p>{status ? 'No equb has this status. Choose another filter.' : 'There are no equbs on this page.'}</p>
        </EmptyState>
      )}
      {data && (
        <div className="card-grid">
          {data.content.map((equb) => (
            <EqubCard key={equb.id} equb={equb} />
          ))}
        </div>
      )}
      {data && data.totalPages > 1 && (
        <PageButtons page={page} totalPages={data.totalPages} onChange={(newPage) => show(status, newPage)} />
      )}
    </>
  )
}
