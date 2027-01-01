import type { ReactNode } from 'react'
import Brand from './Brand.tsx'
import EqubWheel from './EqubWheel.tsx'

// The split page of login and register: brand and wheel on one side, the form on the other.
export default function AuthLayout({ children }: { children: ReactNode }) {
  return (
    <div className="auth">
      <section className="auth-brand">
        <Brand />
        <EqubWheel seats={10} paid={3} mine={4} label="A ring of ten turns around one pot. One turn is highlighted." />
        <div>
          <p className="auth-claim">Everyone pays in. Each round, one member takes the pot.</p>
          <p>See your equbs, your turn and the day you are paid.</p>
        </div>
      </section>
      <main className="auth-form">{children}</main>
    </div>
  )
}
