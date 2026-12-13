export default function LoginPage() {
  return (
    <main className="flex min-h-screen items-center justify-center bg-slate-50 p-4 dark:bg-slate-900">
      <div className="w-full max-w-sm rounded-2xl bg-white p-8 shadow dark:bg-slate-800">
        <h1 className="text-2xl font-semibold text-slate-900 dark:text-white">NeverMiss</h1>
        <p className="mt-2 text-sm text-slate-600 dark:text-slate-300">
          Never lose a commitment in your inbox.
        </p>
        <a
          href="/oauth2/authorization/google"
          className="mt-6 flex w-full items-center justify-center rounded-lg bg-blue-600 px-4 py-2 font-medium text-white hover:bg-blue-700 focus:outline-none focus:ring-2 focus:ring-blue-400"
        >
          Sign in with Google
        </a>
      </div>
    </main>
  )
}