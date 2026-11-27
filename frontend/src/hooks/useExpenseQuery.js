import { useCallback, useMemo } from 'react'
import { useSearchParams } from 'react-router-dom'
import { parseExpenseQuery, toSearchParams } from '../utils/expenseQuery.js'

// Reads the expense list query (filters, sort, page) from the URL and changes it.
// Every change is a navigation, so the browser's back button undoes it.
export function useExpenseQuery() {
  const [searchParams, setSearchParams] = useSearchParams()
  // useSearchParams gives a new object only when the URL's "?..." part changes,
  // so the query (and the data loading that depends on it) changes only then too
  const query = useMemo(() => parseExpenseQuery(searchParams), [searchParams])

  // options: e.g. { replace: true } to replace the current history entry instead of adding a new one
  const change = useCallback(
    (changes, options) => {
      setSearchParams((prev) => toSearchParams({ ...parseExpenseQuery(prev), ...changes }), options)
    },
    [setSearchParams],
  )

  // New filters or sort -> back to page 1, the old page number means nothing for the new results
  const setFilters = useCallback((filters) => change({ ...filters, page: 1 }), [change])
  const setSort = useCallback((sort) => change({ sort, page: 1 }), [change])
  const setPage = useCallback((page, options) => change({ page }, options), [change])

  return { query, setFilters, setSort, setPage }
}
