import { parseISODate } from './dates.js'

// The backend stores plain numbers without a currency; for now the whole app uses one currency
export const CURRENCY = 'PLN'

// Intl is built into the browser. "undefined" as the locale = the browser's language,
// so a Polish browser shows "12,50 zł" and an English one "PLN 12.50".
const amountFormat = new Intl.NumberFormat(undefined, { style: 'currency', currency: CURRENCY })
const dateFormat = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' })

export function formatAmount(amount) {
  return amountFormat.format(amount)
}

export function formatDate(iso) {
  return dateFormat.format(parseISODate(iso))
}

// Months come from the API as "2026-11" (YearMonth on the backend)
function parseMonth(month) {
  const [year, monthNumber] = month.split('-').map(Number)
  return new Date(year, monthNumber - 1, 1)
}

const monthLongFormat = new Intl.DateTimeFormat(undefined, { month: 'long', year: 'numeric' })
const monthShortFormat = new Intl.DateTimeFormat(undefined, { month: 'short', year: '2-digit' })
const monthNameFormat = new Intl.DateTimeFormat(undefined, { month: 'short' })

// "November 2026": tooltips and tables
export function formatMonth(month) {
  return monthLongFormat.format(parseMonth(month))
}

// "Nov 26": chart axis, where space is short (the year still shows where it changes)
export function formatMonthShort(month) {
  return monthShortFormat.format(parseMonth(month))
}

// "Nov": e.g. "+12% vs Oct"
export function formatMonthName(month) {
  return monthNameFormat.format(parseMonth(month))
}

const axisFullFormat = new Intl.NumberFormat(undefined, { maximumFractionDigits: 0 })
const axisCompactFormat = new Intl.NumberFormat(undefined, { notation: 'compact', maximumFractionDigits: 1 })

// Axis ticks: in full while the axis stays under 10 000 ("2,500"), compact above that ("12K" / "12 tys.").
// One style for the whole axis, so it depends on the axis maximum, not on each tick.
export function axisAmountFormatter(maxValue) {
  const format = maxValue < 10000 ? axisFullFormat : axisCompactFormat
  return (value) => format.format(value)
}

const percentFormat = new Intl.NumberFormat(undefined, { style: 'percent', maximumFractionDigits: 0 })
// signDisplay "exceptZero": "+12%", "-8%", but "0%" without a sign
const changeFormat = new Intl.NumberFormat(undefined, {
  style: 'percent',
  maximumFractionDigits: 0,
  signDisplay: 'exceptZero',
})

// 0.453 -> "45%"; a share that would round to "0%" is shown as "<1%", so it doesn't look like nothing
export function formatShare(ratio) {
  return ratio > 0 && ratio < 0.005 ? `<${percentFormat.format(0.01)}` : percentFormat.format(ratio)
}

// 0.12 -> "+12%" (a change, e.g. this month compared with the previous one)
export function formatChange(ratio) {
  return changeFormat.format(ratio)
}

// "1 expense", "3 expenses"
export function formatExpenseCount(count) {
  return count === 1 ? '1 expense' : `${count} expenses`
}
