import { ArrowLeft } from 'lucide-react'
import { Link, useParams } from 'react-router'
import { findCurrentRound, getEqub, getMyEqubs, getRounds, hasStarted, type Equb } from '../api.ts'
import EqubActions from '../components/EqubActions.tsx'
import MemberList from '../components/MemberList.tsx'
import RoundPanel from '../components/RoundPanel.tsx'
import { ActionMessage, ErrorMessage, LoadingCards } from '../components/States.tsx'
import StatusLabel from '../components/StatusLabel.tsx'
import TurnWheel from '../components/TurnWheel.tsx'
import { date, daysFromNow, money } from '../format.ts'
import { getUser } from '../session.ts'
import { useAction } from '../useAction.ts'
import { useLoad } from '../useLoad.ts'

// A member also loads their own turn, which only /api/equbs/mine gives.
async function loadEqub(id: string) {
  const isUser = getUser()?.role === 'USER'
  const [{ equb, members }, rounds, mine] = await Promise.all([
    getEqub(id),
    getRounds(id),
    isUser ? getMyEqubs() : [],
  ])
  const membership = mine.find((my) => my.equb.id === equb.id)
  return { equb, members, rounds, isMember: !!membership, myTurn: membership?.payoutTurn ?? null }
}

export default function EqubDetailPage() {
  const id = useParams().id!
  const { data, error, loading, reload, reloads } = useLoad(`equb ${id}`, () => loadEqub(id))
  const { run, busy, success, failed } = useAction(reload)

  return (
    <>
      <title>{`${data?.equb.name ?? 'Equb'} · Equb Manager`}</title>
      <Link className="back" to="/equbs">
        <ArrowLeft size={18} aria-hidden />
        All equbs
      </Link>
      {error && <ErrorMessage title="This equb cannot be shown" message={error} onRetry={reload} />}
      {!data && !error && <LoadingCards count={2} />}
      {data && (
        <>
          <section className="hero equb-hero">
            <header>
              <h1>{data.equb.name}</h1>
              <StatusLabel status={data.equb.status} />
            </header>
            <TurnWheel equb={data.equb} rounds={data.rounds} myTurn={data.myTurn} />
            <div className="equb-side">
              <Facts data={data} />
              <p>{hint(data.equb, data.isMember)}</p>
              <EqubActions
                equb={data.equb}
                currentRound={findCurrentRound(data.rounds)}
                isMember={data.isMember}
                disabled={busy || loading}
                run={run}
              />
              <ActionMessage success={success} failed={failed} />
            </div>
          </section>

          <div className="two-cards">
            {/* Only an ADMIN and the members may see the payments of a round. */}
            {data.equb.status === 'ACTIVE' && (data.isMember || getUser()?.role === 'ADMIN') && (
              <RoundPanel equbId={data.equb.id} version={reloads} />
            )}
            <MemberList members={data.members} rounds={data.rounds} />
          </div>
        </>
      )}
    </>
  )
}

function Facts({ data: { equb, rounds, myTurn } }: { data: Awaited<ReturnType<typeof loadEqub>> }) {
  const round = findCurrentRound(rounds)
  return (
    <dl className="equb-facts">
      <div>
        <dt>Each member pays</dt>
        <dd>{money(equb.contributionAmount)}</dd>
      </div>
      <div>
        <dt>Round length</dt>
        <dd>
          {equb.roundDays} {equb.roundDays === 1 ? 'day' : 'days'}
        </dd>
      </div>
      <div>
        <dt>Members</dt>
        <dd>{hasStarted(equb) ? equb.memberCount : `${equb.memberCount} of ${equb.memberLimit}`}</dd>
      </div>
      {round && (
        <>
          <div>
            <dt>Due {daysFromNow(round.dueDate)}</dt>
            <dd>{date(round.dueDate)}</dd>
          </div>
          <div>
            <dt>Next recipient</dt>
            <dd>{round.recipient.username}</dd>
          </div>
        </>
      )}
      {myTurn && (
        <div>
          <dt>My turn</dt>
          <dd>
            {myTurn} of {equb.memberCount}
          </dd>
        </div>
      )}
    </dl>
  )
}

// One sentence that says what happens next.
function hint(equb: Equb, isMember: boolean) {
  const full = equb.memberCount >= equb.memberLimit
  switch (equb.status) {
    case 'DRAFT':
      return 'This equb is a draft. Members can join after it is opened.'
    case 'OPEN':
      if (isMember) return 'You are in. You get your turn when the organizer starts the equb.'
      return full ? 'All places are taken. The equb can start now.' : 'This equb is open, and members can join.'
    case 'ACTIVE':
      return 'The pot is paid out after every payment of this round is confirmed.'
    case 'COMPLETED':
      return 'Every member has received the pot once.'
    case 'CANCELLED':
      return 'This equb was cancelled before it started.'
  }
}
