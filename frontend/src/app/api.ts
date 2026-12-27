export type Action = 'SEARCH_HELP' | 'SUMMARIZE_TICKET' | 'SEND_EMAIL' | 'EXPORT_CUSTOMERS'
export type Verdict = 'ALLOW' | 'BLOCK' | 'MASK' | 'REVIEW'
export type Resolution = 'APPROVED' | 'REJECTED'
export type Decision = {
  id: string
  createdAt: string
  action: Action
  agent: string
  verdict: Verdict
  rule: string
  reason: string
  output: string | null
  resolution: Resolution | null
}

export async function api<T>(path: string, method = 'GET', data?: object): Promise<T> {
  const response = await fetch('/api/' + path, {
    method, cache: 'no-store', signal: AbortSignal.timeout(16000),
    headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(data),
  })
  if (response.status === 409) throw new Error('This decision has already been reviewed. Refresh the log.')
  if (!response.ok) throw new Error('The gateway could not confirm this request. Check the services and refresh.')
  return response.status === 204 ? undefined as T : response.json()
}
