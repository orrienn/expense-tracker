import { toISODate } from './dates.js'

// The dashboard period, kept in the URL like the expense list's filters: /dashboard?period=6m
// The default (12m) is left out, so the plain URL is just /dashboard.

export const PERIODS = [
  { value: '6m', label: 'Last 6 months' },
  { value: '12m', label: 'Last 12 months' },
  { value: 'year', label: 'This year' },
]

export const DEFAULT_PERIOD = '12m'

// URL -> period. A missing or hand-edited value (?period=abc) falls back to the default.
export function parsePeriod(searchParams) {
  const value = searchParams.get('period')
  return PERIODS.some((period) => period.value === value) ? value : DEFAULT_PERIOD
}

export function toPeriodSearchParams(period) {
  return period === DEFAULT_PERIOD ? {} : { period }
}

// Period -> { from, to } for GET /api/stats/summary, counted from the browser's local date
// (not the server's, which may be in another time zone). Always whole months up to today:
// "Last 6 months" in November = June 1st to today (the current month counts as one of the six).
export function periodToRange(period, today = new Date()) {
  let start
  if (period === 'year') {
    start = new Date(today.getFullYear(), 0, 1)
  } else {
    const months = period === '6m' ? 6 : 12
    // Date handles a negative month itself: month -3 of 2026 = October 2025
    start = new Date(today.getFullYear(), today.getMonth() - (months - 1), 1)
  }
  return { from: toISODate(start), to: toISODate(today) }
}
