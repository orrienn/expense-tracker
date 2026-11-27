import { useCallback, useEffect, useState } from 'react'
import * as statsApi from '../api/stats.js'

// Loads the stats summary for the given { from, to } and loads it again when the range changes.
// Same pattern as useExpenses: we remember which request the last result belongs to, and the data
// is "loading" whenever that isn't the current request. The old summary stays visible (dimmed) meanwhile.
export function useStatsSummary(range) {
  // Changing this number loads the same summary again ("Try again")
  const [reloadKey, setReloadKey] = useState(0)
  const requestKey = `${JSON.stringify(range)}#${reloadKey}`

  const [result, setResult] = useState({ key: null, data: null, error: null })

  useEffect(() => {
    // A response that arrives after the range changed is dropped
    let ignore = false

    statsApi
      .getStatsSummary(range)
      .then((data) => {
        if (!ignore) setResult({ key: requestKey, data, error: null })
      })
      .catch((error) => {
        if (!ignore) setResult((prev) => ({ key: requestKey, data: prev.data, error }))
      })

    return () => {
      ignore = true
    }
  }, [range, requestKey])

  const loading = result.key !== requestKey

  const reload = useCallback(() => {
    setReloadKey((key) => key + 1)
  }, [])

  return {
    data: result.data,
    loading,
    // An error belongs only to the request it came from; a new request starts without one
    error: loading ? null : result.error,
    reload,
  }
}
