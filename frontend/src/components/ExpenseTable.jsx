import { formatAmount, formatDate } from '../utils/format.js'
import Button from './Button.jsx'
import styles from './ExpenseTable.module.css'

const ARIA_SORT = { asc: 'ascending', desc: 'descending' }

// A column header that sorts by "field" when clicked. sort: the current sort, e.g. "amount,asc".
// Clicking the active column flips the direction; clicking another one starts with descending
// (newest / largest first, usually what you want to see).
function SortableHeader({ field, label, sort, onSortChange, className }) {
  const [activeField, direction] = sort.split(',')
  const active = activeField === field
  const nextSort = active && direction === 'desc' ? `${field},asc` : `${field},desc`

  return (
    // aria-sort tells screen readers which column the table is sorted by
    <th scope="col" className={className} aria-sort={active ? ARIA_SORT[direction] : undefined}>
      <button type="button" className={styles.sortButton} onClick={() => onSortChange(nextSort)}>
        {label}
        {/* The arrow is decoration only; aria-sort already says the same */}
        <span className={active ? styles.sortIcon : styles.sortIconInactive} aria-hidden="true">
          {active ? (direction === 'desc' ? '▼' : '▲') : '↕'}
        </span>
      </button>
    </th>
  )
}

// The list of expenses. Editing and deleting are handled by the page (onEdit / onDelete),
// sorting too (onSortChange), because the backend sorts the whole list, not just this page.
// deletingId: the expense being deleted right now, its buttons are disabled.
function ExpenseTable({ expenses, sort, onSortChange, onEdit, onDelete, deletingId }) {
  return (
    <div className={styles.scroll}>
      <table className={styles.table}>
        <thead>
          <tr>
            <SortableHeader field="date" label="Date" sort={sort} onSortChange={onSortChange} />
            <th scope="col">Description</th>
            <th scope="col">Category</th>
            <SortableHeader
              field="amount"
              label="Amount"
              sort={sort}
              onSortChange={onSortChange}
              className={styles.amount}
            />
            {/* Visually empty header, but screen readers still get a column name */}
            <th scope="col">
              <span className="visually-hidden">Actions</span>
            </th>
          </tr>
        </thead>
        <tbody>
          {expenses.map((expense) => {
            const busy = expense.id === deletingId
            return (
              <tr key={expense.id}>
                <td className={styles.date}>{formatDate(expense.date)}</td>
                <td className={styles.description}>
                  {expense.description ?? <span className={styles.muted}>No description</span>}
                </td>
                <td>{expense.category?.name ?? <span className={styles.muted}>Uncategorized</span>}</td>
                <td className={styles.amount}>{formatAmount(expense.amount)}</td>
                <td>
                  <div className={styles.actions}>
                    <Button variant="secondary" onClick={() => onEdit(expense)} disabled={busy}>
                      Edit
                    </Button>
                    <Button variant="danger" onClick={() => onDelete(expense)} disabled={busy}>
                      {busy ? 'Deleting…' : 'Delete'}
                    </Button>
                  </div>
                </td>
              </tr>
            )
          })}
        </tbody>
      </table>
    </div>
  )
}

export default ExpenseTable
