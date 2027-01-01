import type { ReactNode } from 'react'
import { Navigate } from 'react-router'
import { getPayments, type NamedPayment, type PaymentStatus } from '../api.ts'
import { useListParams } from '../useListParams.ts'
import { useLoad } from '../useLoad.ts'
import PageButtons from './PageButtons.tsx'
import PaymentRow from './PaymentRow.tsx'
import { EmptyState, ErrorMessage, LoadingCards } from './States.tsx'
import StatusFilter from './StatusFilter.tsx'

const PAGE_SIZE = 8

type Props = {
  filters: { value: PaymentStatus | null; label: string }[] // the first one is used when the address has none
  version: number // changes after an action, and then the list loads again
  showMember?: boolean
  buttons?: (payment: NamedPayment) => ReactNode
}

// Payments with a filter and page buttons. "My payments" and "Payment review" both use it.
export default function PaymentList({ filters, version, showMember, buttons }: Props) {
  const params = useListParams<PaymentStatus>()
  const { page, show } = params
  const status = params.status ?? filters[0].value
  const { data, error, reload } = useLoad(
    `payments ${status} ${page}`,
    () => getPayments(status, page - 1, PAGE_SIZE),
    version,
  )

  // After the last payment of the last page is confirmed, that page no longer exists.
  if (data && data.totalPages > 0 && page > data.totalPages) {
    return <Navigate to={`?${status ? `status=${status}&` : ''}page=${data.totalPages}`} replace />
  }

  return (
    <>
      <StatusFilter options={filters} current={status} onChange={(newStatus) => show(newStatus)} />
      {error && <ErrorMessage title="The payments cannot be shown" message={error} onRetry={reload} />}
      {!data && !error && <LoadingCards count={3} className="payment-list" />}
      {data?.content.length === 0 && (
        <EmptyState title={status === 'SUBMITTED' ? 'No payment is waiting' : 'No payments here'}>
          <p>{status ? 'No payment has this status now.' : 'Your payments are listed here after you send one.'}</p>
        </EmptyState>
      )}
      {data && data.content.length > 0 && (
        <ul className="payment-list">
          {data.content.map((payment) => (
            <PaymentRow key={payment.id} payment={payment} showMember={showMember}>
              {buttons?.(payment)}
            </PaymentRow>
          ))}
        </ul>
      )}
      {data && data.totalPages > 1 && (
        <PageButtons page={page} totalPages={data.totalPages} onChange={(newPage) => show(params.status, newPage)} />
      )}
    </>
  )
}
