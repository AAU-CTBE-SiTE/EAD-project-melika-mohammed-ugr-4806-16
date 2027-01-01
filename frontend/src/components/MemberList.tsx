import type { Member, Round } from '../api.ts'
import { getUser } from '../session.ts'

// The members, in the order they joined. A name gets a note when their round is known.
export default function MemberList({ members, rounds }: { members: Member[]; rounds: Round[] }) {
  return (
    <section className="card">
      <h2>Members</h2>
      {members.length === 0 && <p className="soft">Nobody has joined yet.</p>}
      <ul className="lines">
        {members.map((member) => {
          const round = rounds.find(({ recipient }) => recipient.userId === member.userId)
          return (
            <li key={member.userId}>
              <span>
                <b>{member.username}</b>
                {member.username === getUser()?.username && ' (you)'}
              </span>
              {round && (
                <span className="soft">
                  {round.status === 'PAID_OUT' ? `Received the pot in round ${round.roundNo}` : 'Receives the next pot'}
                </span>
              )}
            </li>
          )
        })}
      </ul>
    </section>
  )
}
