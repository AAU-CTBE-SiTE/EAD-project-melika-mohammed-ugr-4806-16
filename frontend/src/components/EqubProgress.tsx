import { hasStarted, type Equb } from '../api.ts'
import EqubWheel from './EqubWheel.tsx'

// Before the start, the wheel shows the places that are taken.
// After it, the wheel shows the rounds that are paid out. There is one round per member.
export function progressText(equb: Equb) {
  return hasStarted(equb)
    ? `${equb.paidRounds} of ${equb.memberCount} rounds paid out`
    : `${equb.memberCount} of ${equb.memberLimit} places taken`
}

type Props = { equb: Equb; highlighted?: number | null; small?: boolean }

export default function EqubProgress({ equb, highlighted, small }: Props) {
  const started = hasStarted(equb)
  return (
    <EqubWheel
      seats={started ? equb.memberCount : equb.memberLimit}
      filled={started ? equb.paidRounds : equb.memberCount}
      highlighted={highlighted}
      label={progressText(equb)}
      small={small}
    />
  )
}
