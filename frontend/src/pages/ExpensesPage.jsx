import { useEffect, useState } from 'react'
import { getErrorMessage } from '../api/errors.js'
import Button from '../components/Button.jsx'
import ErrorAlert from '../components/ErrorAlert.jsx'
import ExpenseFilters from '../components/ExpenseFilters.jsx'
import ExpenseForm from '../components/ExpenseForm.jsx'
import ExpenseTable from '../components/ExpenseTable.jsx'
import Modal from '../components/Modal.jsx'
import Pagination from '../components/Pagination.jsx'
import { useCategories } from '../hooks/useCategories.js'
import { useExpenseQuery } from '../hooks/useExpenseQuery.js'
import { useExpenses } from '../hooks/useExpenses.js'
import { EMPTY_FILTERS, hasActiveFilters, pickFilters } from '../utils/expenseQuery.js'
import { formatAmount, formatDate } from '../utils/format.js'
import styles from './ExpensesPage.module.css'

const MISSING_MESSAGE = 'This expense or its category no longer exists. The list has been refreshed.'

function ExpensesPage() {
  // Filters, sort and page live in the URL (see useExpenseQuery)
  const { query, setFilters, setSort, setPage } = useExpenseQuery()
  const { data: expensePage, loading, error, reload, add, update, remove } = useExpenses(query)
  // Categories for the <select> in the form and in the filters
  const categoriesState = useCategories()

  // null = modal closed; { expense: null } = adding; { expense } = editing that expense
  const [modal, setModal] = useState(null)
  const [deletingId, setDeletingId] = useState(null)
  // Page-level message, e.g. when an expense was already deleted in another tab
  const [notice, setNotice] = useState(null)

  const filtered = hasActiveFilters(query)

  // The page number is past the end, e.g. after deleting the only expense on the last page,
  // or a link with ?page=99. Jump to the last existing page; "replace" so the back button
  // doesn't return to the empty page.
  const pastLastPage =
    !loading && expensePage && expensePage.content.length === 0 && query.page > 1
  const lastPage = Math.max(expensePage?.totalPages ?? 1, 1)
  useEffect(() => {
    if (pastLastPage) setPage(lastPage, { replace: true })
  }, [pastLastPage, lastPage, setPage])

  // 404: the expense or the chosen category was deleted elsewhere -> refresh both lists
  function handleMissing() {
    setNotice(MISSING_MESSAGE)
    reload()
    categoriesState.reload()
  }

  async function handleSubmit(payload) {
    try {
      if (modal.expense) {
        await update(modal.expense.id, payload)
      } else {
        await add(payload)
      }
      setModal(null)
    } catch (err) {
      if (err.response?.status === 404) {
        setModal(null)
        handleMissing()
        return
      }
      throw err // other errors are shown inside the form
    }
  }

  async function handleDelete(expense) {
    const what = expense.description ? ` "${expense.description}"` : ''
    const confirmed = window.confirm(
      `Delete ${formatAmount(expense.amount)}${what} from ${formatDate(expense.date)}?`,
    )
    if (!confirmed) return

    setNotice(null)
    setDeletingId(expense.id)
    try {
      await remove(expense.id)
    } catch (err) {
      if (err.response?.status === 404) {
        handleMissing()
      } else {
        setNotice(`Couldn't delete the expense. ${getErrorMessage(err)}`)
      }
    } finally {
      setDeletingId(null)
    }
  }

  function clearFilters() {
    setFilters(EMPTY_FILTERS)
  }

  function renderContent() {
    // Only before the very first page arrives; later loads keep the old table visible (dimmed)
    if (!expensePage && loading) {
      return <p className={styles.status}>Loading expenses…</p>
    }

    if (error) {
      return (
        <div className={styles.loadError}>
          <ErrorAlert>Couldn&apos;t load expenses. {getErrorMessage(error)}</ErrorAlert>
          <div className={styles.errorActions}>
            <Button variant="secondary" onClick={reload}>
              Try again
            </Button>
            {filtered && (
              <Button variant="secondary" onClick={clearFilters}>
                Clear filters
              </Button>
            )}
          </div>
        </div>
      )
    }

    // While the page number is being corrected (see pastLastPage above), show nothing new yet
    if (pastLastPage) {
      return null
    }

    const cardClasses = [styles.card, loading && styles.refreshing].filter(Boolean).join(' ')

    if (expensePage.totalElements === 0) {
      return (
        <div className={cardClasses}>
          {filtered ? (
            <div className={styles.emptyFiltered}>
              <p className={styles.empty}>No expenses match your filters.</p>
              <Button variant="secondary" onClick={clearFilters}>
                Clear filters
              </Button>
            </div>
          ) : (
            <p className={styles.empty}>No expenses yet. Click &quot;Add expense&quot; to record your first one.</p>
          )}
        </div>
      )
    }

    return (
      // aria-busy: tells screen readers the content is being updated
      <div className={cardClasses} aria-busy={loading}>
        <ExpenseTable
          expenses={expensePage.content}
          sort={query.sort}
          onSortChange={setSort}
          onEdit={(expense) => {
            setNotice(null)
            setModal({ expense })
          }}
          onDelete={handleDelete}
          deletingId={deletingId}
        />
        <div className={styles.pagination}>
          {/* The page number of the loaded data (API counts from 0), not of the URL: while the next page
              is loading, the summary must still describe the rows that are on screen */}
          <Pagination
            page={expensePage.page + 1}
            pageSize={expensePage.size}
            itemCount={expensePage.content.length}
            totalElements={expensePage.totalElements}
            totalPages={expensePage.totalPages}
            onPageChange={setPage}
            disabled={loading}
          />
        </div>
      </div>
    )
  }

  const appliedFilters = pickFilters(query)

  return (
    <section>
      <div className={styles.header}>
        <div>
          <h1 className={styles.title}>Expenses</h1>
          <p className={styles.subtitle}>Filter, sort and browse everything you&apos;ve spent.</p>
        </div>
        <Button
          onClick={() => {
            setNotice(null)
            setModal({ expense: null })
          }}
        >
          Add expense
        </Button>
      </div>

      {/* key: a new set of applied filters (e.g. after the back button) resets the panel's draft inputs.
          Only the filters, not sort/page: sorting the table must not wipe what's typed but not applied yet. */}
      <ExpenseFilters
        key={JSON.stringify(appliedFilters)}
        filters={appliedFilters}
        categories={categoriesState.categories}
        onApply={setFilters}
      />

      {notice && <ErrorAlert className={styles.alert}>{notice}</ErrorAlert>}
      {renderContent()}

      <Modal open={modal !== null} title={modal?.expense ? 'Edit expense' : 'Add expense'} onClose={() => setModal(null)}>
        <ExpenseForm
          expense={modal?.expense ?? null}
          categories={categoriesState.categories}
          categoriesLoading={categoriesState.loading}
          categoriesError={categoriesState.error}
          onSubmit={handleSubmit}
          onCancel={() => setModal(null)}
        />
      </Modal>
    </section>
  )
}

export default ExpensesPage
