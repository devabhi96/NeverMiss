import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { Link } from 'react-router'
import { updateSettings, type Me, type Settings } from '../api'

const TONES = ['FORMAL', 'FRIENDLY', 'CONCISE', 'NEUTRAL']

export default function SettingsPage({ me }: { me: Me }) {
  const queryClient = useQueryClient()
  const zones = Intl.supportedValuesOf('timeZone')
  if (!zones.includes(me.settings.timeZone)) zones.unshift(me.settings.timeZone)

  const { register, handleSubmit, formState } = useForm<Settings>({
    defaultValues: me.settings,
  })

  const save = useMutation({
    mutationFn: updateSettings,
    onSuccess: (saved) => queryClient.setQueryData(['me'], { ...me, settings: saved }),
  })

  const field =
    'mt-1 w-full rounded-lg border border-slate-300 bg-white p-2 text-slate-900 dark:border-slate-600 dark:bg-slate-700 dark:text-white'

  return (
    <main className="min-h-screen bg-slate-50 p-6 dark:bg-slate-900">
      <div className="mx-auto max-w-xl rounded-2xl bg-white p-6 shadow dark:bg-slate-800">
        <Link to="/" className="text-sm text-blue-600 underline">
          ← Back
        </Link>
        <h1 className="mt-2 text-xl font-semibold text-slate-900 dark:text-white">Settings</h1>

        <form onSubmit={handleSubmit((values) => save.mutate(values))} className="mt-4 space-y-4">
          <label className="block text-sm text-slate-700 dark:text-slate-200">
            Time zone
            <select {...register('timeZone')} className={field}>
              {zones.map((z) => (
                <option key={z} value={z}>
                  {z}
                </option>
              ))}
            </select>
          </label>

          <label className="block text-sm text-slate-700 dark:text-slate-200">
            Default reply tone
            <select {...register('defaultTone')} className={field}>
              {TONES.map((t) => (
                <option key={t} value={t}>
                  {t}
                </option>
              ))}
            </select>
          </label>

          <label className="block text-sm text-slate-700 dark:text-slate-200">
            Keep email text for (days)
            <input
              type="number"
              {...register('bodyRetentionDays', { valueAsNumber: true, min: 1, max: 365, required: true })}
              className={field}
            />
            {formState.errors.bodyRetentionDays && (
              <span className="text-red-600">Enter a number from 1 to 365.</span>
            )}
          </label>

          <label className="flex items-center gap-2 text-sm text-slate-700 dark:text-slate-200">
            <input type="checkbox" {...register('analysisEnabled')} />
            Analyse my email with AI
          </label>

          <button
            type="submit"
            disabled={save.isPending}
            className="rounded-lg bg-blue-600 px-4 py-2 text-white hover:bg-blue-700 disabled:opacity-50"
          >
            {save.isPending ? 'Saving…' : 'Save'}
          </button>
          {save.isSuccess && <p className="text-sm text-green-600">Saved.</p>}
          {save.isError && <p className="text-sm text-red-600">Could not save. Please try again.</p>}
        </form>
      </div>
    </main>
  )
}