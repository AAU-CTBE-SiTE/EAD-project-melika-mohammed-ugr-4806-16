type Props = {
  seats: number // one part of the ring per member
  paid: number // how many rounds are already paid out
  mine: number // the turn that is highlighted
  label: string // what a screen reader says
}

const RADIUS = 80

// Draws an equb as a ring. Each part is one turn, and turn 1 starts at the top.
export default function EqubWheel({ seats, paid, mine, label }: Props) {
  const gap = seats > 1 ? 5 : 0 // degrees between two parts
  const size = 360 / seats

  return (
    <svg className="wheel" viewBox="0 0 200 200" role="img" aria-label={label}>
      <g className="wheel-ring">
        {Array.from({ length: seats }, (_, i) => {
          const turn = i + 1
          const state = turn === mine ? 'mine' : turn <= paid ? 'paid' : 'waiting'
          return (
            // pathLength=360 lets us write the length of a part in degrees.
            <circle
              key={turn}
              className={`seat-${state}`}
              cx="100"
              cy="100"
              r={RADIUS}
              pathLength={360}
              strokeDasharray={`${Math.max(size - gap, 1)} 360`}
              transform={`rotate(${i * size + gap / 2 - 90} 100 100)`}
            />
          )
        })}
      </g>
      <circle className="wheel-pot" cx="100" cy="100" r="40" />
      <text x="100" y="107" textAnchor="middle">
        Pot
      </text>
    </svg>
  )
}
