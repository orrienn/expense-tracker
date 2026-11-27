import { isValidISODate } from './dates.js'

// What the expense list shows (filters + sort + page), kept in the URL:
//   /expenses?from=2026-11-01&categoryId=5&sort=amount,asc&page=2
// The URL is the single source of truth: the back button undoes a change and a filtered list can be shared.
//
// Inside the app a query is an object of strings (like form inputs) plus the page number:
//   { from, to, category, minAmount, maxAmount, sort, page }
// category: '' = all, 'none' = uncategorized, '5' = the category with id 5.
// page is counted from 1 (what the user sees); the API counts from 0.

export const DEFAULT_SORT = 'date,desc'
const SORTS = ['date,desc', 'date,asc', 'amount,desc', 'amount,asc']

export const UNCATEGORIZED = 'none'

export const EMPTY_FILTERS = { from: '', to: '', category: '', minAmount: '', maxAmount: '' }

// Amounts in the URL are already normalized ("12.50", never "12,50").
// Same limits as validateFilterAmount: max 10 digits (leading zeros don't count), max 2 decimals.
const AMOUNT_PATTERN = /^0*\d{1,10}(\.\d{1,2})?$/
// Limited length, so the backend's Long/Integer can't overflow (that would be a 400)
const ID_PATTERN = /^[1-9]\d{0,15}$/
const PAGE_PATTERN = /^[1-9]\d{0,5}$/

// URL -> query. Anything invalid (e.g. a hand-edited ?page=abc or ?from=2026-02-31) is silently ignored,
// so the backend only ever gets values it accepts and the page never fails because of a bad link.
export function parseExpenseQuery(searchParams) {
  const get = (name) => searchParams.get(name) ?? ''

  let from = isValidISODate(get('from')) ? get('from') : ''
  let to = isValidISODate(get('to')) ? get('to') : ''
  if (from && to && from > to) {
    from = ''
    to = ''
  }

  let minAmount = AMOUNT_PATTERN.test(get('minAmount')) ? get('minAmount') : ''
  let maxAmount = AMOUNT_PATTERN.test(get('maxAmount')) ? get('maxAmount') : ''
  if (minAmount && maxAmount && Number(minAmount) > Number(maxAmount)) {
    minAmount = ''
    maxAmount = ''
  }

  let category = ''
  if (ID_PATTERN.test(get('categoryId'))) {
    category = get('categoryId')
  } else if (get('uncategorized') === 'true') {
    category = UNCATEGORIZED
  }

  return {
    from,
    to,
    category,
    minAmount,
    maxAmount,
    sort: SORTS.includes(get('sort')) ? get('sort') : DEFAULT_SORT,
    page: PAGE_PATTERN.test(get('page')) ? Number(get('page')) : 1,
  }
}

// query -> URL. Empty and default values are left out, so with no filters the URL is just /expenses.
export function toSearchParams(query) {
  const params = new URLSearchParams()
  for (const name of ['from', 'to', 'minAmount', 'maxAmount']) {
    if (query[name]) params.set(name, query[name])
  }
  if (query.category === UNCATEGORIZED) {
    params.set('uncategorized', 'true')
  } else if (query.category) {
    params.set('categoryId', query.category)
  }
  if (query.sort !== DEFAULT_SORT) params.set('sort', query.sort)
  if (query.page > 1) params.set('page', String(query.page))
  return params
}

// query -> parameters of GET /api/expenses (same names as the URL, but the page counted from 0)
export function toApiParams(query) {
  const params = Object.fromEntries(toSearchParams(query))
  params.sort = query.sort
  params.page = query.page - 1
  return params
}

export function hasActiveFilters(query) {
  return Object.keys(EMPTY_FILTERS).some((name) => query[name] !== '')
}

export function pickFilters(query) {
  return Object.fromEntries(Object.keys(EMPTY_FILTERS).map((name) => [name, query[name]]))
}
