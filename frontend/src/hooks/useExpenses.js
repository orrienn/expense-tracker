import { useCallback, useEffect, useMemo, useState } from 'react'
import * as expensesApi from '../api/expenses.js'
import { toApiParams } from '../utils/expenseQuery.js'

// Loads one page of expenses for the given query (see useExpenseQuery) and reloads it when the query changes.
//
// Unlike useCategories, add/update/remove don't patch the list locally: with filters and pages
// a new expense may not match the filters or may belong on another page, and the totals change.
// So after every change we simply load the current page again.
//
// Instead of a separate "loading" flag, we remember which request the last result belongs to.
// The list is loading whenever that isn't the current request. This way the effect never has to
// set state synchronously (the React hooks lint rule warns about that), and an old page stays visible
// (dimmed) while the next one is loading.
export function useExpenses(query) {
  const params = useMemo(() => toApiParams(query), [query])
  // Changing this number loads the same page again (after add/update/remove or "Try again")
  const [reloadKey, setReloadKey] = useState(0)
  const requestKey = `${JSON.stringify(params)}#${reloadKey}`

  // data: the last loaded page ({ content, page, size, totalElements, totalPages }), null before the first one
  const [result, setResult] = useState({ key: null, data: null, error: null })

  useEffect(() => {
    // Same "ignore" trick as in useCategories: a response that arrives after the query changed is dropped
    let ignore = false

    expensesApi
      .getExpenses(params)
      .then((data) => {
        if (!ignore) setResult({ key: requestKey, data, error: null })
      })
      .catch((error) => {
        if (!ignore) setResult((prev) => ({ key: requestKey, data: prev.data, error }))
      })

    return () => {
      ignore = true
    }
  }, [params, requestKey])

  const loading = result.key !== requestKey

  const reload = useCallback(() => {
    setReloadKey((key) => key + 1)
  }, [])

  // These throw on failure (e.g. 404), so the calling page/form can show the error
  const add = useCallback(
    async (expense) => {
      await expensesApi.createExpense(expense)
      reload()
    },
    [reload],
  )

  const update = useCallback(
    async (id, expense) => {
      await expensesApi.updateExpense(id, expense)
      reload()
    },
    [reload],
  )

  const remove = useCallback(
    async (id) => {
      await expensesApi.deleteExpense(id)
      reload()
    },
    [reload],
  )

  return {
    data: result.data,
    loading,
    // An error belongs only to the request it came from; a new request starts without one
    error: loading ? null : result.error,
    reload,
    add,
    update,
    remove,
  }
}
