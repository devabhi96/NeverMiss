import { Link } from 'react-router'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { logout, type Me } from '../api'


export default function HomePage({ me }: { me: Me }) {
  const queryClient = useQueryClient()
  const signOut = useMutation({
    mutationFn: logout,
    onSuccess: () => queryClient.setQueryData(['me'], null),
  })

  return (
    <main className="min-h-screen bg-slate-50 p-6 dark:bg-slate-900">
      <div className="mx-auto max-w-xl rounded-2xl bg-white p-6 shadow dark:bg-slate-800">
        <h1 className="text-xl font-semibold text-slate-900 dark:text-white">
          Hello, {me.displayName ?? me.email}
        </h1>
        <p className="mt-1 text-sm text-slate-600 dark:text-slate-300">{me.email}</p>
        <p className="mt-4 text-sm text-slate-600 dark:text-slate-300">
          Time zone: {me.settings.timeZone} · Tone: {me.settings.defaultTone}
        </p>
        <Link to="/settings" className="mt-4 inline-block text-sm text-blue-600 underline">
  Settings
</Link>
        <button
          onClick={() => signOut.mutate()}
          disabled={signOut.isPending}
          className="mt-6 rounded-lg border border-slate-300 px-4 py-2 text-sm text-slate-800 hover:bg-slate-100 disabled:opacity-50 dark:border-slate-600 dark:text-slate-100 dark:hover:bg-slate-700"
        >
          {signOut.isPending ? 'Signing out…' : 'Sign out'}
        </button>
        {signOut.isError && (
          <p className="mt-3 text-sm text-red-600">Could not sign out. Please try again.</p>
        )}
      </div>
    </main>
    
  )
}