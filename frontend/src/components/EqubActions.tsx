import { useState } from 'react'
import { changeEqub, payOut, potOf, type Equb, type Round } from '../api.ts'
import { money } from '../format.ts'
import { getUser } from '../session.ts'
import type { Run } from '../useAction.ts'
import ConfirmDialog from './ConfirmDialog.tsx'

type Action = {
  label: string
  failure: string // the title of the error message
  run: () => Promise<string> // returns the success message
  question?: string // only for actions that need a confirmation
  style?: 'secondary' | 'payout'
}

type Props = { equb: Equb; currentRound?: Round; isMember: boolean; disabled: boolean; run: Run }

// Only the buttons that this role may use in this state. The backend checks the same rules again.
export default function EqubActions({ equb, currentRound, isMember, disabled, run }: Props) {
  const [asking, setAsking] = useState<Action>()
  const isAdmin = getUser()?.role === 'ADMIN'
  const actions = isAdmin ? adminActions(equb, currentRound) : memberActions(equb, isMember)
  const start = (action: Action) => run(action.failure, action.run)

  return (
    <div className="button-row">
      {actions.map((action) => (
        <button
          key={action.label}
          type="button"
          className={`button ${action.style ?? ''}`}
          disabled={disabled}
          onClick={() => (action.question ? setAsking(action) : start(action))}
        >
          {action.label}
        </button>
      ))}
      {asking && (
        <ConfirmDialog
          title={`${asking.label}?`}
          confirmLabel={`Yes, ${asking.label.toLowerCase()}`}
          onConfirm={() => start(asking)}
          onClose={() => setAsking(undefined)}
        >
          {asking.question}
        </ConfirmDialog>
      )}
    </div>
  )
}

function adminActions(equb: Equb, round?: Round): Action[] {
  const cancel: Action = {
    label: 'Cancel equb',
    failure: 'The equb was not cancelled',
    question: `${equb.name} ends for everyone who joined. You cannot undo this.`,
    style: 'secondary',
    run: async () => {
      await changeEqub(equb.id, 'cancel')
      return 'The equb is cancelled.'
    },
  }

  if (equb.status === 'DRAFT') {
    const open: Action = {
      label: 'Open equb',
      failure: 'The equb was not opened',
      run: async () => {
        await changeEqub(equb.id, 'open')
        return 'The equb is open. Members can join now.'
      },
    }
    return [open, cancel]
  }

  if (equb.status === 'OPEN') {
    const start: Action = {
      label: 'Start equb',
      failure: 'The equb was not started',
      question: `The turns of ${equb.memberCount} members are shuffled once, and nobody can join after that. You cannot undo this.`,
      run: async () => {
        await changeEqub(equb.id, 'start')
        return 'The equb has started. Round 1 collects payments now.'
      },
    }
    return [start, cancel]
  }

  if (equb.status === 'ACTIVE' && round) {
    const pot = money(potOf(equb))
    const pay: Action = {
      label: 'Pay out',
      failure: 'The pot was not paid out',
      question: `${round.recipient.username} receives ${pot} for round ${round.roundNo}. You cannot undo this.`,
      style: 'payout',
      run: async () => {
        const paid = await payOut(equb.id)
        const last = paid.roundNo === equb.memberCount
        return `${paid.recipient.username} received ${pot}. ${last ? 'The equb is completed.' : `Round ${paid.roundNo + 1} starts now.`}`
      },
    }
    return [pay]
  }
  return []
}

function memberActions(equb: Equb, isMember: boolean): Action[] {
  if (equb.status !== 'OPEN' || isMember || equb.memberCount >= equb.memberLimit) return []
  const join: Action = {
    label: 'Join equb',
    failure: 'You did not join',
    run: async () => {
      await changeEqub(equb.id, 'join')
      return 'You joined. Your turn is set when the equb starts.'
    },
  }
  return [join]
}
