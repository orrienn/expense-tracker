import { Link } from 'react-router-dom'
import { getErrorMessage } from '../api/errors.js'
import Button from '../components/Button.jsx'
import CategoryBreakdown from '../components/CategoryBreakdown.jsx'
import ErrorAlert from '../components/ErrorAlert.jsx'
import MonthlyChart from '../components/MonthlyChart.jsx'
import SelectField from '../components/SelectField.jsx'
import StatTile from '../components/StatTile.jsx'
import { useDashboardPeriod } from '../hooks/useDashboardPeriod.js'
import { useStatsSummary } from '../hooks/useStatsSummary.js'
import {
  formatAmount,
  formatChange,
  formatDate,
  formatExpenseCount,
  formatMonthName,
} from '../utils/format.js'
import { PERIODS } from '../utils/statsPeriod.js'
import styles from './DashboardPage.module.css'

// "This month" and "Last month" are the last two entries of byMonth: the period always ends today.
// In January with "This year" there is only one month, so there's no previous one.
function MonthTiles({ byMonth }) {
  const current = byMonth[byMonth.length - 1]
  const previous = byMonth.length > 1 ? byMonth[byMonth.length - 2] : null

  return (
    <>
      <StatTile label="This month" value={formatAmount(current.total)}>
        <p>{formatExpenseCount(current.count)}</p>
        {/* No percentage against a month without expenses (that would be a division by zero) */}
        {previous && previous.total > 0 && (
          <p>
            {formatChange((current.total - previous.total) / previous.total)} vs {formatMonthName(previous.month)}
          </p>
        )}
      </StatTile>
      {previous && (
        <StatTile label="Last month" value={formatAmount(previous.total)}>
          <p>{formatExpenseCount(previous.count)}</p>
        </StatTile>
      )}
    </>
  )
}

function DashboardPage() {
  const { period, range, setPeriod } = useDashboardPeriod()
  const { data: summary, loading, error, reload } = useStatsSummary(range)

  function renderContent() {
    // Only before the very first summary arrives; later loads keep the old one visible (dimmed)
    if (!summary && loading) {
      return <p className={styles.status}>Loading statistics…</p>
    }

    if (error) {
      return (
        <div className={styles.loadError}>
          <ErrorAlert>Couldn&apos;t load statistics. {getErrorMessage(error)}</ErrorAlert>
          <Button variant="secondary" onClick={reload}>
            Try again
          </Button>
        </div>
      )
    }

    const contentClasses = [styles.content, loading && styles.refreshing].filter(Boolean).join(' ')

    if (summary.count === 0) {
      return (
        <div className={contentClasses}>
          <div className={styles.card}>
            <p className={styles.empty}>
              No expenses in this period. <Link to="/expenses">Go to Expenses</Link> to add one.
            </p>
          </div>
        </div>
      )
    }

    return (
      // aria-busy: tells screen readers the content is being updated
      <div className={contentClasses} aria-busy={loading}>
        <div className={styles.tiles}>
          <StatTile label="Total" value={formatAmount(summary.total)}>
            <p>{formatExpenseCount(summary.count)}</p>
          </StatTile>
          <MonthTiles byMonth={summary.byMonth} />
        </div>

        <section className={styles.card} aria-labelledby="by-month-title">
          <h2 id="by-month-title" className={styles.cardTitle}>
            Spending by month
          </h2>
          <div className={styles.chart}>
            <MonthlyChart months={summary.byMonth} />
          </div>
        </section>

        <section className={styles.card} aria-labelledby="by-category-title">
          <h2 id="by-category-title" className={styles.cardTitle}>
            Spending by category
          </h2>
          <p className={styles.cardSubtitle}>Select a category to see its expenses.</p>
          <div className={styles.categories}>
            <CategoryBreakdown
              categories={summary.byCategory}
              total={summary.total}
              from={summary.from}
              to={summary.to}
            />
          </div>
        </section>
      </div>
    )
  }

  return (
    <section>
      <div className={styles.header}>
        <div>
          <h1 className={styles.title}>Dashboard</h1>
          {/* The dates the numbers below are for (from the response, so they always match the data) */}
          {summary && (
            <p className={styles.subtitle}>
              {formatDate(summary.from)} – {formatDate(summary.to)}
            </p>
          )}
        </div>
        <div className={styles.period}>
          <SelectField id="dashboard-period" label="Period" value={period} onChange={setPeriod}>
            {PERIODS.map(({ value, label }) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </SelectField>
        </div>
      </div>

      {renderContent()}
    </section>
  )
}

export default DashboardPage
