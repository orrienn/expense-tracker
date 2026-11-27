import { Link } from 'react-router-dom'
import { DEFAULT_SORT, EMPTY_FILTERS, UNCATEGORIZED, toSearchParams } from '../utils/expenseQuery.js'
import { formatAmount, formatExpenseCount, formatShare } from '../utils/format.js'
import styles from './CategoryBreakdown.module.css'

// Link to the expense list filtered to one category and the dashboard's period
function expensesLink(category, from, to) {
  const search = toSearchParams({
    ...EMPTY_FILTERS,
    from,
    to,
    category: category ? String(category.id) : UNCATEGORIZED,
    sort: DEFAULT_SORT,
    page: 1,
  })
  return `/expenses?${search}`
}

// Spending per category as a list of horizontal bars: name, amount and share of the total in text,
// and a bar as long as the share. Built from plain HTML + a small SVG instead of a Recharts chart,
// because every row is a link: links are focusable and work with the keyboard, SVG shapes in a chart aren't.
// categories: byCategory from the stats summary (largest first), total: the whole period's total.
function CategoryBreakdown({ categories, total, from, to }) {
  return (
    <ul className={styles.list}>
      {categories.map(({ category, total: amount, count }) => {
        const share = amount / total

        return (
          <li key={category?.id ?? UNCATEGORIZED}>
            <Link to={expensesLink(category, from, to)} className={styles.row}>
              <span className={styles.label}>
                <span className={category ? styles.name : `${styles.name} ${styles.uncategorized}`}>
                  {category ? category.name : 'Uncategorized'}
                </span>
                <span className={styles.count}>{formatExpenseCount(count)}</span>
              </span>
              <span className={styles.amount}>{formatAmount(amount)}</span>
              <span className={styles.share}>{formatShare(share)}</span>
              {/* Decoration only (the share is already in the text), so screen readers skip it.
                  The width is an SVG attribute in %, so no inline style is needed. */}
              <svg className={styles.bar} aria-hidden="true">
                <rect className={styles.track} width="100%" height="100%" rx="4" />
                <rect className={styles.fill} width={`${share * 100}%`} height="100%" rx="4" />
              </svg>
            </Link>
          </li>
        )
      })}
    </ul>
  )
}

export default CategoryBreakdown
