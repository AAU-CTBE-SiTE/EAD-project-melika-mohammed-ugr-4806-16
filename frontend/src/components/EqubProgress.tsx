import { hasStarted, type EqubSummary } from '../api.ts'
import EqubWheel from './EqubWheel.tsx'

// Before the start, the wheel shows the places that are taken.
// After it, the wheel shows the rounds that are paid out. There is one round per member.
export function progressText({ equb, memberCount, paidRounds }: EqubSummary) {
  return hasStarted(equb)
    ? `${paidRounds} of ${memberCount} rounds paid out`
    : `${memberCount} of ${equb.memberLimit} places taken`
}

type Props = { summary: EqubSummary; highlighted?: number | null; small?: boolean }

export default function EqubProgress({ summary, highlighted, small }: Props) {
  const started = hasStarted(summary.equb)
  return (
    <EqubWheel
      seats={started ? summary.memberCount : summary.equb.memberLimit}
      filled={started ? summary.paidRounds : summary.memberCount}
      highlighted={highlighted}
      label={progressText(summary)}
      small={small}
    />
  )
}
