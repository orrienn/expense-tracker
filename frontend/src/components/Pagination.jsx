import Button from './Button.jsx'
import styles from './Pagination.module.css'

// "Showing 21–40 of 57" + Previous / Next. page is counted from 1.
// itemCount: how many items are on this page (the last page is usually not full).
// disabled: e.g. while the next page is loading, so a double click doesn't skip a page.
function Pagination({ page, pageSize, itemCount, totalElements, totalPages, onPageChange, disabled = false }) {
  const first = (page - 1) * pageSize + 1
  const last = first + itemCount - 1

  return (
    <nav className={styles.pagination} aria-label="Pagination">
      <p className={styles.summary}>
        Showing {first}–{last} of {totalElements}
      </p>
      {totalPages > 1 && (
        <div className={styles.controls}>
          <Button variant="secondary" onClick={() => onPageChange(page - 1)} disabled={disabled || page <= 1}>
            ← Previous
          </Button>
          {/* aria-live: screen readers announce the new page number after a change */}
          <span className={styles.current} aria-live="polite">
            Page {page} of {totalPages}
          </span>
          <Button
            variant="secondary"
            onClick={() => onPageChange(page + 1)}
            disabled={disabled || page >= totalPages}
          >
            Next →
          </Button>
        </div>
      )}
    </nav>
  )
}

export default Pagination
