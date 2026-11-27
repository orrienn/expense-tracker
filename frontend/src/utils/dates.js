// Dates as "YYYY-MM-DD" strings: the format of <input type="date"> and of the API (LocalDate on the backend).

// Date -> "YYYY-MM-DD" in the user's *local* time zone. Not date.toISOString(): that uses UTC,
// so e.g. at 00:30 in Poland it would still say yesterday.
export function toISODate(date) {
  const month = String(date.getMonth() + 1).padStart(2, '0') // getMonth() is 0-based
  const day = String(date.getDate()).padStart(2, '0')
  return `${date.getFullYear()}-${month}-${day}`
}

export function todayISO() {
  return toISODate(new Date())
}

// "2026-11-15" -> Date at local midnight. Not new Date("2026-11-15"): that means midnight UTC,
// which west of Greenwich is still the previous day.
export function parseISODate(iso) {
  const [year, month, day] = iso.split('-').map(Number)
  return new Date(year, month - 1, day)
}

// "2026-02-31" has the right shape but isn't a real day: Date silently turns it into March 3rd,
// so converting back gives a different string.
export function isValidISODate(text) {
  return /^\d{4}-\d{2}-\d{2}$/.test(text) && toISODate(parseISODate(text)) === text
}
