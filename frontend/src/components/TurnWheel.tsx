import { useEffect, useRef, type CSSProperties } from 'react'
import { findCurrentRound, hasStarted, potOf, type Equb, type Round } from '../api.ts'
import { date, dayOf, money } from '../format.ts'
import { LOOKS } from './EqubCard.tsx'

type Props = { equb: Equb; rounds: Round[]; myTurn: number | null }

// The big wheel of the detail page. Each part is one turn, and the arrow at the top points at the current one.
// After a payout the ring turns by one part. CSS animates this, because only the angle changes.
export default function TurnWheel({ equb, rounds, myTurn }: Props) {
  const started = hasStarted(equb)
  const seats = started ? equb.memberCount : equb.memberLimit
  const current = findCurrentRound(rounds)?.roundNo
  const size = 360 / seats
  const gap = Math.min(4, size / 4)
  // A completed equb has no current round, so the last turn stays at the top.
  const ringAngle = ((current ?? Math.max(equb.paidRounds, 1)) - 1) * size
  const pot = money(potOf(equb))

  // After a payout on a phone, the wheel may be above the screen. This brings it back.
  const wheel = useRef<HTMLDivElement>(null)
  const shownPaidRounds = useRef(equb.paidRounds)
  useEffect(() => {
    if (shownPaidRounds.current === equb.paidRounds) return
    shownPaidRounds.current = equb.paidRounds
    wheel.current?.scrollIntoView({ block: 'nearest' })
  }, [equb.paidRounds])

  function stateOf(turn: number) {
    if (!started) return turn <= equb.memberCount ? 'paid' : 'waiting'
    if (turn === current) return 'current'
    return turn <= equb.paidRounds ? 'paid' : 'waiting'
  }

  return (
    <div className={`turn-wheel ${LOOKS[equb.status] ?? ''}`} ref={wheel}>
      {/* The key makes a new ring when the equb starts, because places then become turns. */}
      <svg key={String(started)} viewBox="-6 -18 212 222" aria-hidden>
        <g className="turning" style={rotate(-ringAngle)}>
          {Array.from({ length: seats }, (_, i) => {
            const turn = i + 1
            const middle = i * size
            return (
              <g key={turn} className={`turn-${stateOf(turn)}`}>
                {/* The middle of a part is at its angle, so the current part is exactly under the arrow. */}
                <Arc radius={84} length={size - gap} middle={middle} />
                {turn === myTurn && <Arc radius={101} length={size - gap} middle={middle} className="my-turn" />}
                {started && (
                  <g style={rotate(middle)}>
                    {/* The text turns back by the same angle, so it is always upright. */}
                    <text className="turning" x="100" y="16" style={{ ...rotate(ringAngle - middle), transformOrigin: '100px 16px' }}>
                      {turn === myTurn ? 'You' : turn}
                    </text>
                  </g>
                )}
              </g>
            )
          })}
        </g>
        {current && <path className="arrow" d="M91 -16 h18 l-9 12 z" />}
        <circle className="pot-circle" cx="100" cy="100" r="58" />
        <text className="pot-text" x="100" y="82">
          {started ? 'Pot' : 'Pot when full'}
        </text>
        {/* A long amount gets a smaller font, so it stays inside the circle. */}
        <text className="pot-text pot-number" x="100" y="100" style={{ fontSize: Math.min(18, 165 / pot.length) }}>
          {pot}
        </text>
        <text className="pot-text" x="100" y="118">
          {centreText(equb, current)}
        </text>
      </svg>

      {started && (
        <ul className="legend" aria-hidden>
          <li className="turn-paid">Paid out</li>
          <li className="turn-current">Now</li>
          <li className="turn-waiting">Waiting</li>
        </ul>
      )}
      <TurnList equb={equb} rounds={rounds} myTurn={myTurn} />
    </div>
  )
}

function centreText(equb: Equb, current?: number) {
  if (current) return `Round ${current} of ${equb.memberCount}`
  if (hasStarted(equb)) return 'All paid out'
  return `${equb.memberCount} of ${equb.memberLimit} places`
}

// The same wheel in words, only for screen readers. The names of later turns are not in the API.
function TurnList({ equb, rounds, myTurn }: Props) {
  if (!hasStarted(equb)) {
    return (
      <p className="sr-only">
        {equb.memberCount} of {equb.memberLimit} places are taken. The turns are set when the equb starts.
      </p>
    )
  }
  return (
    <ol className="sr-only" aria-label="Turns of this equb">
      {Array.from({ length: equb.memberCount }, (_, i) => {
        const turn = i + 1
        const round = rounds.find(({ roundNo }) => roundNo === turn)
        return (
          <li key={turn}>
            Turn {turn}
            {turn === myTurn && ', your turn'}
            {!round && ', waiting'}
            {round?.status === 'PAID_OUT' && `, ${round.recipient.username} was paid on ${dayOf(round.paidOutAt!)}`}
            {round?.status === 'COLLECTING' &&
              `, the current round, ${round.recipient.username} is next, due on ${date(round.dueDate)}`}
          </li>
        )
      })}
    </ol>
  )
}

type ArcProps = { radius: number; length: number; middle: number; className?: string }

// A part of a circle. pathLength=360 lets us write its length in degrees.
function Arc({ radius, length, middle, className = 'part' }: ArcProps) {
  return (
    <circle
      className={className}
      cx="100"
      cy="100"
      r={radius}
      pathLength={360}
      strokeDasharray={`${length} 360`}
      transform={`rotate(${middle - length / 2 - 90} 100 100)`}
    />
  )
}

function rotate(degrees: number): CSSProperties {
  return { transform: `rotate(${degrees}deg)`, transformOrigin: '100px 100px' }
}
