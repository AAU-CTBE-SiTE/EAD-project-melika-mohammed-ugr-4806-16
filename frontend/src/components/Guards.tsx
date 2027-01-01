import { Navigate, Outlet, useLocation } from 'react-router'
import { getUser, homePath, type Role } from '../session.ts'

// <Outlet /> is the page inside the guard.

// Sends logged-out users to /login and remembers the page they wanted.
export function RequireLogin() {
  const location = useLocation()
  if (!getUser()) {
    return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />
  }
  return <Outlet />
}

// Sends a user with another role to their own dashboard.
export function RequireRole({ role }: { role: Role }) {
  return getUser()?.role === role ? <Outlet /> : <Navigate to={homePath()} replace />
}
