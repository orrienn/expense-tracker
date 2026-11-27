import { lazy } from 'react'
import { Navigate, Route, Routes } from 'react-router-dom'
import AppLayout from './components/AppLayout.jsx'
import GuestRoute from './components/GuestRoute.jsx'
import ProtectedRoute from './components/ProtectedRoute.jsx'
import CategoriesPage from './pages/CategoriesPage.jsx'
import ExpensesPage from './pages/ExpensesPage.jsx'
import LoginPage from './pages/LoginPage.jsx'
import NotFoundPage from './pages/NotFoundPage.jsx'
import RegisterPage from './pages/RegisterPage.jsx'

// Loaded only when first needed: the dashboard brings Recharts (a large library), so it goes into
// a separate file and the login page and the expense list don't have to download it.
// While it downloads, the <Suspense> in AppLayout shows a loading message.
const DashboardPage = lazy(() => import('./pages/DashboardPage.jsx'))

// The list of routes
function App() {
  return (
    <Routes>
      <Route path="/" element={<Navigate to="/dashboard" replace />} />

      {/* Only for logged-out users */}
      <Route element={<GuestRoute />}>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
      </Route>

      {/* Only for logged-in users: ProtectedRoute checks login, AppLayout adds the top bar */}
      <Route element={<ProtectedRoute />}>
        <Route element={<AppLayout />}>
          <Route path="/dashboard" element={<DashboardPage />} />
          <Route path="/expenses" element={<ExpensesPage />} />
          <Route path="/categories" element={<CategoriesPage />} />
        </Route>
      </Route>

      {/* "*" matches any path that doesn't match the routes above */}
      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  )
}

export default App
