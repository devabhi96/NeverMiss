import { useQuery } from '@tanstack/react-query'
import { Navigate, Route, Routes } from 'react-router'
import { fetchMe } from './api'
import HomePage from './pages/HomePage'
import LoginPage from './pages/LoginPage'
import SettingsPage from './pages/SettingsPage'


export default function App() {
  const { data: me, isPending, isError, refetch } = useQuery({
    queryKey: ['me'],
    queryFn: fetchMe,
  })

  if (isPending) {
    return <p className="p-6 text-slate-600 dark:text-slate-300">Loading…</p>
  }

  if (isError) {
    return (
      <div className="p-6">
        <p className="text-red-600">Could not reach the server.</p>
        <button onClick={() => refetch()} className="mt-2 underline">
          Try again
        </button>
      </div>
    )
  }

  return (
    <Routes>
      <Route path="/login" element={me ? <Navigate to="/" replace /> : <LoginPage />} />
      <Route path="/" element={me ? <HomePage me={me} /> : <Navigate to="/login" replace />} />
      <Route path="*" element={<Navigate to="/" replace />} />
      <Route path="/settings" element={me ? <SettingsPage me={me} /> : <Navigate to="/login" replace />} />
    </Routes>
  )
}