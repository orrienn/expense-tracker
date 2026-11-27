import { Bar, BarChart, CartesianGrid, Tooltip, XAxis, YAxis } from 'recharts'
import {
  axisAmountFormatter,
  formatAmount,
  formatExpenseCount,
  formatMonth,
  formatMonthShort,
} from '../utils/format.js'
import styles from './MonthlyChart.module.css'

// Recharts draws SVG, so colors are SVG attributes (fill, stroke). They take CSS variables too,
// which keeps every color in index.css.
const AXIS_TICK = { fill: 'var(--color-chart-axis)', fontSize: 12 }

// Recharts renders this inside its tooltip box and passes the hovered bar's data in "payload"
function MonthTooltip({ active, payload }) {
  if (!active || !payload?.length) return null
  const { month, total, count } = payload[0].payload

  return (
    <div className={styles.tooltip}>
      <p className={styles.tooltipValue}>{formatAmount(total)}</p>
      <p className={styles.tooltipLabel}>
        {formatMonth(month)} · {formatExpenseCount(count)}
      </p>
    </div>
  )
}

// Column chart of spending per month. months: byMonth from the stats summary
// ([{ month: '2026-11', total, count }], every month of the period, so an empty month is a zero bar).
function MonthlyChart({ months }) {
  const maxTotal = Math.max(...months.map((month) => month.total))

  return (
    <>
      {/* responsive: the chart takes the size of its element, set in CSS (.chart).
          Recharts makes the chart focusable; with the arrow keys the tooltip moves from month to month.
          aria-label names it for screen readers (not a <title>: browsers show that as a hover tooltip too). */}
      <BarChart
        responsive
        className={styles.chart}
        aria-label="Spending by month. Use the left and right arrow keys to read each month."
        data={months}
        margin={{ top: 8, right: 8, bottom: 0, left: 0 }}
      >
        {/* Horizontal grid lines only: they help read the height of a column */}
        <CartesianGrid vertical={false} stroke="var(--color-chart-grid)" />
        <XAxis
          dataKey="month"
          tickFormatter={formatMonthShort}
          tick={AXIS_TICK}
          tickLine={false}
          axisLine={{ stroke: 'var(--color-chart-grid)' }}
        />
        {/* width="auto": as wide as the longest tick label */}
        <YAxis
          width="auto"
          tickFormatter={axisAmountFormatter(maxTotal)}
          tick={AXIS_TICK}
          tickLine={false}
          axisLine={false}
        />
        <Tooltip content={<MonthTooltip />} cursor={{ fill: 'var(--color-chart-cursor)' }} isAnimationActive={false} />
        {/* Thin columns (max 24px) with a rounded top; the hovered one gets darker */}
        <Bar
          dataKey="total"
          fill="var(--color-chart-bar)"
          activeBar={{ fill: 'var(--color-chart-bar-active)' }}
          radius={[4, 4, 0, 0]}
          maxBarSize={24}
        />
      </BarChart>

      {/* The same data as a table for screen readers (a chart is just shapes to them) */}
      <table className="visually-hidden">
        <caption>Spending by month</caption>
        <thead>
          <tr>
            <th scope="col">Month</th>
            <th scope="col">Amount</th>
            <th scope="col">Expenses</th>
          </tr>
        </thead>
        <tbody>
          {months.map(({ month, total, count }) => (
            <tr key={month}>
              <th scope="row">{formatMonth(month)}</th>
              <td>{formatAmount(total)}</td>
              <td>{count}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </>
  )
}

export default MonthlyChart
