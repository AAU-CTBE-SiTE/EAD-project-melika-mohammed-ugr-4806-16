import { CalendarClock, ReceiptText } from 'lucide-react'
import { Link } from 'react-router'
import { getPayments, type ActiveEqub } from '../api.ts'
import { date, daysFromNow, daysUntil, money } from '../format.ts'
import { useLoad } from '../useLoad.ts'
import { ErrorMessage } from './States.tsx'

const DUE_SOON_DAYS = 7
const MAX_ROWS = 3

// What the ADMIN should look at first. "equbs" are the active equbs, and the earliest due date is first.
export default function Attention({ equbs }: { equbs: ActiveEqub[] }) {
  // The payments load on their own. If payment-service is down, the rest of the page still works.
  const { data: payments, error, reload } = useLoad('waiting-payments', () => getPayments('SUBMITTED', 0, MAX_ROWS))

  // Rounds that are already late have a negative number of days, so they are included.
  const dueSoon = equbs.filter(({ currentRound }) => currentRound && daysUntil(currentRound.dueDate) <= DUE_SOON_DAYS)

  return (
    <div className="attention">
      <section className={`card ${payments?.totalElements ? 'needs-action' : ''}`}>
        <header>
          <span className="icon-tile">
            <ReceiptText size={22} aria-hidden />
          </span>
          <h3>
            <Link to="/review">Payments waiting for review</Link>
          </h3>
          {payments && <strong>{payments.totalElements}</strong>}
        </header>
        {error && <ErrorMessage message={error} onRetry={reload} />}
        {!payments && !error && <p>Loading…</p>}
        {payments?.totalElements === 0 && <p>No payment is waiting.</p>}
        <ul>
          {payments?.content.map((payment) => (
            <li key={payment.id}>
              <span>
                <b>{payment.username}</b> in {payment.equbName}, round {payment.roundNo}
              </span>
              <b>{money(payment.amount)}</b>
            </li>
          ))}
        </ul>
        {payments && payments.totalElements > MAX_ROWS && <p>and {payments.totalElements - MAX_ROWS} more</p>}
      </section>

      <section className={`card ${dueSoon.length ? 'needs-action' : ''}`}>
        <header>
          <span className="icon-tile">
            <CalendarClock size={22} aria-hidden />
          </span>
          <h3>Rounds due soon</h3>
          <strong>{dueSoon.length}</strong>
        </header>
        {dueSoon.length === 0 && <p>No round is due in the next {DUE_SOON_DAYS} days.</p>}
        <ul>
          {dueSoon.slice(0, MAX_ROWS).map(({ equb, currentRound }) => (
            <li key={equb.id}>
              <span>
                <Link to={`/equbs/${equb.id}`}>{equb.name}</Link>, round {currentRound!.roundNo}
              </span>
              <span>
                {date(currentRound!.dueDate)}, <b>{daysFromNow(currentRound!.dueDate)}</b>
              </span>
            </li>
          ))}
        </ul>
        {dueSoon.length > MAX_ROWS && <p>and {dueSoon.length - MAX_ROWS} more</p>}
      </section>
    </div>
  )
}
