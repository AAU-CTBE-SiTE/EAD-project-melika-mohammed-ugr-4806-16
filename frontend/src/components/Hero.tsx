import type { ReactNode } from 'react'
import { greeting } from '../format.ts'
import { getUser } from '../session.ts'

// The navy band at the top of both dashboards. The greeting shows at once, the children after loading.
export default function Hero({ children }: { children?: ReactNode }) {
  return (
    <section className="hero">
      <h1>
        {greeting()}, {getUser()?.username}
      </h1>
      {children && <div className="hero-body">{children}</div>}
    </section>
  )
}
