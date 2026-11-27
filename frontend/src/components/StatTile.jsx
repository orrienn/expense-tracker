import styles from './StatTile.module.css'

// One headline number on the dashboard: a label, the value and optional detail lines below it
// (e.g. the number of expenses, the change against the previous month).
function StatTile({ label, value, children }) {
  return (
    <div className={styles.tile}>
      <p className={styles.label}>{label}</p>
      <p className={styles.value}>{value}</p>
      {children && <div className={styles.details}>{children}</div>}
    </div>
  )
}

export default StatTile
