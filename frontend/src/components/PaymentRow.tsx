import type { ReactNode } from 'react'
import { Link } from 'react-router'
import type { NamedPayment } from '../api.ts'
import { dayOf, money } from '../format.ts'
import PaymentLabel from './PaymentLabel.tsx'

type Props = { payment: NamedPayment; showMember?: boolean; children?: ReactNode }

// One payment in a list. "children" are the buttons of the ADMIN.
export default function PaymentRow({ payment, showMember, children }: Props) {
  return (
    <li className="card payment-row">
      <div>
        <h3>{showMember ? payment.username : <EqubLink payment={payment} />}</h3>
        <p>
          {showMember && (
            <>
              <EqubLink payment={payment} />,{' '}
            </>
          )}
          round {payment.roundNo}
        </p>
      </div>
      <strong className="amount">{money(payment.amount)}</strong>
      <div>
        <p>Sent {dayOf(payment.submittedAt)}</p>
        <p>Reference {payment.reference}</p>
      </div>
      {children || <PaymentLabel status={payment.status} />}
    </li>
  )
}

function EqubLink({ payment }: { payment: NamedPayment }) {
  return <Link to={`/equbs/${payment.equbId}`}>{payment.equbName}</Link>
}
