import { CircleCheck, CircleDashed } from 'lucide-react'
import { Link } from 'react-router'
import { getRoundStatus, type RoundStatus } from '../api.ts'
import { useLoad } from '../useLoad.ts'
import PaymentLabel from './PaymentLabel.tsx'
import { ErrorMessage } from './States.tsx'

// Who has paid in the current round. It loads on its own, because it needs payment-service.
// If that service is down, the rest of the page still works.
// "version" changes when the page loads again, and then this panel also loads again.
export default function RoundPanel({ equbId, version }: { equbId: number; version: number }) {
  const { data: status, error, reload } = useLoad(`round ${equbId}`, () => getRoundStatus(equbId), version)

  return (
    <section className="card round-panel">
      <h2>Payments{status && ` of round ${status.roundNo}`}</h2>
      {error && <ErrorMessage title="The payments cannot be shown" message={error} onRetry={reload} />}
      {!status && !error && <p className="soft">Loading…</p>}
      {status?.members && <AdminView status={status} members={status.members} />}
      {status?.ownStatus && <MemberView status={status} ownStatus={status.ownStatus} />}
    </section>
  )
}

function AdminView({ status, members }: { status: RoundStatus; members: NonNullable<RoundStatus['members']> }) {
  const missing = status.memberCount - status.paidCount
  return (
    <>
      <p className={missing > 0 ? 'missing' : 'complete'}>
        {missing > 0
          ? `${missing} of ${status.memberCount} payments ${missing === 1 ? 'is' : 'are'} missing`
          : 'Every payment is confirmed. You can pay out.'}
      </p>
      <ul className="lines">
        {members.map((member) => (
          <li key={member.userId}>
            <b>{member.username}</b>
            <span className={member.paid ? 'paid' : 'not-paid'}>
              {member.paid ? <CircleCheck size={18} aria-hidden /> : <CircleDashed size={18} aria-hidden />}
              {member.paid ? 'Paid' : 'Not paid'}
            </span>
          </li>
        ))}
      </ul>
      {missing > 0 && (
        <p className="soft">
          A payment counts after you confirm it. <Link to="/review">Review payments</Link>
        </p>
      )}
    </>
  )
}

function MemberView({ status, ownStatus }: { status: RoundStatus; ownStatus: NonNullable<RoundStatus['ownStatus']> }) {
  const mustSend = ownStatus === 'NOT_SUBMITTED' || ownStatus === 'REJECTED'
  return (
    <>
      <p className="paid-count">
        <strong>
          {status.paidCount} of {status.memberCount}
        </strong>{' '}
        members have paid
      </p>
      <ul className="lines">
        <li>
          <b>My payment</b>
          <PaymentLabel status={ownStatus} />
        </li>
      </ul>
      {mustSend && (
        <Link className="button" to="/payments">
          {ownStatus === 'REJECTED' ? 'Send it again' : 'Send my payment'}
        </Link>
      )}
    </>
  )
}
