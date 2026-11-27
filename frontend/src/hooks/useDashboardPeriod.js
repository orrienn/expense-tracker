import { useCallback, useMemo } from 'react'
import { useSearchParams } from 'react-router-dom'
import { parsePeriod, periodToRange, toPeriodSearchParams } from '../utils/statsPeriod.js'

// Reads the dashboard period from the URL (?period=6m) and changes it; like useExpenseQuery,
// every change is a navigation, so the back button undoes it.
export function useDashboardPeriod() {
  const [searchParams, setSearchParams] = useSearchParams()
  const period = parsePeriod(searchParams)
  // Memoized, so the stats are loaded again only when the period changes, not on every render.
  // ("today" is taken at that moment; a tab left open past midnight keeps yesterday until the next change)
  const range = useMemo(() => periodToRange(period), [period])

  const setPeriod = useCallback(
    (value) => setSearchParams(toPeriodSearchParams(value)),
    [setSearchParams],
  )

  return { period, range, setPeriod }
}
