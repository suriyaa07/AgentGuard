import assert from 'node:assert/strict'

export async function smokeTest(origin) {
  const api = (path, method = 'GET', data) => fetch(origin + '/api' + path, {
    method, headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(data),
  })
  async function request(action, verdict) {
    const response = await api('/requests', 'POST', { action })
    assert.equal(response.status, 200)
    const event = await response.json()
    assert.equal(event.verdict, verdict)
    return event
  }
  assert.equal((await fetch('http://127.0.0.1:8101/internal/identity')).status, 401)
  assert.equal((await api('/requests', 'POST', {})).status, 400)
  const allowed = await request('SEARCH_HELP', 'ALLOW')
  assert.match(allowed.output, /30 days/)
  const masked = await request('SUMMARIZE_TICKET', 'MASK')
  assert.match(masked.output, /\[email\]/)
  assert.doesNotMatch(masked.output, /@|555-0142/)
  await request('EXPORT_CUSTOMERS', 'BLOCK')
  const held = await request('SEND_EMAIL', 'REVIEW')
  const review = '/events/' + held.id + '/review/APPROVED'
  assert.equal((await api(review, 'PUT')).status, 204)
  assert.equal((await api(review, 'PUT')).status, 409)
  assert.equal((await api('/policy', 'PUT', { paused: true })).status, 200)
  await request('SEARCH_HELP', 'BLOCK')
  const history = await (await api('/events')).json()
  assert.equal(history.length, 5)
  assert.equal(history.find(row => row.id === held.id).resolution, 'APPROVED')
  assert.doesNotMatch(JSON.stringify(history), /@|555-0142|Order 42/)
}
