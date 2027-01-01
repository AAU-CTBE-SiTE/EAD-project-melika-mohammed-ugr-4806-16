import { Navigate, Route, Routes } from 'react-router'
import Layout from './components/Layout.tsx'
import { RequireLogin, RequireRole } from './components/Guards.tsx'
import AdminDashboardPage from './pages/AdminDashboardPage.tsx'
import CreateEqubPage from './pages/CreateEqubPage.tsx'
import EqubDetailPage from './pages/EqubDetailPage.tsx'
import EqubListPage from './pages/EqubListPage.tsx'
import LoginPage from './pages/LoginPage.tsx'
import MemberDashboardPage from './pages/MemberDashboardPage.tsx'
import MyPaymentsPage from './pages/MyPaymentsPage.tsx'
import PaymentReviewPage from './pages/PaymentReviewPage.tsx'
import RegisterPage from './pages/RegisterPage.tsx'
import { homePath } from './session.ts'

// All addresses of the app. A guard protects every route that is written inside it.
export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />

      <Route element={<RequireLogin />}>
        <Route element={<Layout />}>
          <Route path="/equbs" element={<EqubListPage />} />
          <Route path="/equbs/:id" element={<EqubDetailPage />} />

          <Route element={<RequireRole role="USER" />}>
            <Route path="/dashboard" element={<MemberDashboardPage />} />
            <Route path="/payments" element={<MyPaymentsPage />} />
          </Route>

          <Route element={<RequireRole role="ADMIN" />}>
            <Route path="/admin" element={<AdminDashboardPage />} />
            {/* React Router prefers this exact path over /equbs/:id. */}
            <Route path="/equbs/new" element={<CreateEqubPage />} />
            <Route path="/review" element={<PaymentReviewPage />} />
          </Route>
        </Route>
      </Route>

      {/* "/" and every unknown address open the dashboard of this role, or /login. */}
      <Route path="*" element={<Navigate to={homePath()} replace />} />
    </Routes>
  )
}
