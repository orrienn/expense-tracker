import client from './client.js'

// Statistics of the logged-in user's expenses.
// params: { from: '2025-12-01', to: '2026-11-27' } (both optional on the backend, the dashboard always sends them).
// Returns: { from, to, total, count,
//            byCategory: [{ category: { id, name } | null, total, count }]  (largest total first),
//            byMonth: [{ month: '2026-11', total, count }] }                 (every month of the period, oldest first)
export async function getStatsSummary(params) {
  const { data } = await client.get('/stats/summary', { params })
  return data
}
