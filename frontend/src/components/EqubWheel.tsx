type Props = {
  seats: number // one part of the ring per turn
  filled: number // how many parts are done, counted from the top
  highlighted?: number | null // the turn with its own colour
  label: string // what a screen reader says
  small?: boolean // without the word in the middle
}

// Draws an equb as a ring. Each part is one turn, and turn 1 starts at the top.
export default function EqubWheel({ seats, filled, highlighted, label, small }: Props) {
  const size = 360 / seats
  const gap = seats > 1 ? Math.min(5, size / 4) : 0 // degrees between two parts

  return (
    <svg className={small ? 'wheel wheel-small' : 'wheel'} viewBox="0 0 200 200" role="img" aria-label={label}>
      <g className="wheel-ring">
        {Array.from({ length: seats }, (_, i) => {
          const turn = i + 1
          const state = turn === highlighted ? 'highlighted' : turn <= filled ? 'filled' : 'waiting'
          return (
            // pathLength=360 lets us write the length of a part in degrees.
            <circle
              key={turn}
              className={`seat-${state}`}
              cx="100"
              cy="100"
              r="84"
              pathLength={360}
              strokeDasharray={`${size - gap} 360`}
              transform={`rotate(${i * size + gap / 2 - 90} 100 100)`}
            />
          )
        })}
      </g>
      <circle className="wheel-pot" cx="100" cy="100" r="40" />
      {!small && (
        <text x="100" y="107" textAnchor="middle">
          Pot
        </text>
      )}
    </svg>
  )
}
