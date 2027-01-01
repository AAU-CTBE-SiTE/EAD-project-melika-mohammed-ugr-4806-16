import { LayoutDashboard, LogOut, ReceiptText, UsersRound } from 'lucide-react'
import { useEffect } from 'react'
import { NavLink, Outlet, useLocation } from 'react-router'
import { getUser, logOut, type Role } from '../session.ts'
import Brand from './Brand.tsx'

// Each menu item names the roles that may use it.
const MENU: { to: string; label: string; icon: typeof LogOut; roles: Role[] }[] = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard, roles: ['USER'] },
  { to: '/admin', label: 'Overview', icon: LayoutDashboard, roles: ['ADMIN'] },
  { to: '/equbs', label: 'Equbs', icon: UsersRound, roles: ['USER', 'ADMIN'] },
  { to: '/payments', label: 'Payments', icon: ReceiptText, roles: ['USER'] },
  { to: '/review', label: 'Review', icon: ReceiptText, roles: ['ADMIN'] },
]

// The frame around every page after login. On a phone, CSS moves the menu to the bottom.
export default function Layout() {
  const user = getUser()
  const { pathname, search } = useLocation()

  // A new page or a new list page starts at the top. The browser does this only for full page loads.
  useEffect(() => {
    window.scrollTo(0, 0)
  }, [pathname, search])

  if (!user) return null // RequireLogin already sends these users away.

  return (
    <div className="layout">
      <header className="sidebar">
        <Brand />
        <nav className="menu" aria-label="Main menu">
          {MENU.filter((item) => item.roles.includes(user.role)).map(({ to, label, icon: Icon }) => (
            <NavLink key={to} to={to}>
              <Icon size={20} aria-hidden />
              {label}
            </NavLink>
          ))}
        </nav>
        <div className="account">
          <p>
            <strong>{user.username}</strong>
            <span>{user.role === 'ADMIN' ? 'Organizer' : 'Member'}</span>
          </p>
          <button type="button" onClick={() => logOut()}>
            <LogOut size={18} aria-hidden />
            Log out
          </button>
        </div>
      </header>
      <main>
        <Outlet />
      </main>
    </div>
  )
}
