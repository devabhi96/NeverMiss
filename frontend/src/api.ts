export type Settings = {
  timeZone: string
  defaultTone: string
  bodyRetentionDays: number
  analysisEnabled: boolean
}

export type Me = {
  id: string
  email: string
  displayName: string | null
  settings: Settings
}

export async function fetchMe(): Promise<Me | null> {
  const res = await fetch('/api/v1/auth/me')
  if (res.status === 401) return null
  if (!res.ok) throw new Error(`Request failed (${res.status})`)
  return res.json()
}

function csrfToken(): string {
  const entry = document.cookie.split('; ').find((c) => c.startsWith('XSRF-TOKEN='))
  return entry ? decodeURIComponent(entry.split('=')[1]) : ''
}

export async function logout(): Promise<void> {
  const res = await fetch('/api/v1/auth/logout', {
    method: 'POST',
    headers: { 'X-XSRF-TOKEN': csrfToken() },
  })
  if (!res.ok) throw new Error(`Logout failed (${res.status})`)
}

export async function updateSettings(settings: Settings): Promise<Settings> {
  const res = await fetch('/api/v1/users/me/settings', {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': csrfToken() },
    body: JSON.stringify(settings),
  })
  if (!res.ok) throw new Error(`Save failed (${res.status})`)
  return res.json()
}