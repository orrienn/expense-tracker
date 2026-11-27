import { useState } from 'react'
import { EMPTY_FILTERS, UNCATEGORIZED } from '../utils/expenseQuery.js'
import { hasErrors, normalizeAmount, validateFilterAmount } from '../utils/validation.js'
import Button from './Button.jsx'
import styles from './ExpenseFilters.module.css'
import FormField from './FormField.jsx'
import SelectField from './SelectField.jsx'

function validateFilters(filters) {
  const errors = {
    minAmount: validateFilterAmount(filters.minAmount),
    maxAmount: validateFilterAmount(filters.maxAmount),
    to: filters.from && filters.to && filters.from > filters.to ? "'To' must be on or after 'From'." : null,
  }
  if (!errors.minAmount && !errors.maxAmount && filters.minAmount && filters.maxAmount) {
    if (Number(normalizeAmount(filters.minAmount)) > Number(normalizeAmount(filters.maxAmount))) {
      errors.maxAmount = "'Max' must not be less than 'Min'."
    }
  }
  return errors
}

// Filter panel above the expense table. The inputs are a draft: nothing is loaded until "Apply"
// (or Enter), so typing "150" doesn't send three requests.
// filters: the currently applied ones (from the URL). The page gives this component a "key" built from them,
// so when they change from outside (back button, "Clear filters" elsewhere) React creates it anew
// and the draft starts again from the applied values.
function ExpenseFilters({ filters, categories, onApply }) {
  const [draft, setDraft] = useState(filters)
  const [errors, setErrors] = useState({})

  function updateField(field) {
    return (value) => {
      setDraft((prev) => ({ ...prev, [field]: value }))
      // A range error is shown under the second field but depends on both, so clear it from either
      const related = { from: 'to', minAmount: 'maxAmount' }[field]
      setErrors((prev) => ({ ...prev, [field]: null, ...(related && { [related]: null }) }))
    }
  }

  function handleSubmit(event) {
    event.preventDefault()
    const newErrors = validateFilters(draft)
    setErrors(newErrors)
    if (hasErrors(newErrors)) return

    onApply({
      ...draft,
      minAmount: normalizeAmount(draft.minAmount),
      maxAmount: normalizeAmount(draft.maxAmount),
    })
  }

  function handleClear() {
    setDraft(EMPTY_FILTERS)
    setErrors({})
    onApply(EMPTY_FILTERS)
  }

  return (
    <form onSubmit={handleSubmit} noValidate className={styles.panel} aria-label="Filter expenses">
      <div className={styles.fields}>
        <FormField id="filter-from" label="From" type="date" value={draft.from} onChange={updateField('from')} />
        <FormField
          id="filter-to"
          label="To"
          type="date"
          value={draft.to}
          onChange={updateField('to')}
          error={errors.to}
        />
        <SelectField id="filter-category" label="Category" value={draft.category} onChange={updateField('category')}>
          <option value="">All categories</option>
          <option value={UNCATEGORIZED}>Uncategorized</option>
          {categories.map((category) => (
            <option key={category.id} value={category.id}>
              {category.name}
            </option>
          ))}
        </SelectField>
        <FormField
          id="filter-min-amount"
          label="Min amount"
          value={draft.minAmount}
          onChange={updateField('minAmount')}
          error={errors.minAmount}
          autoComplete="off"
          inputMode="decimal"
          placeholder="0.00"
        />
        <FormField
          id="filter-max-amount"
          label="Max amount"
          value={draft.maxAmount}
          onChange={updateField('maxAmount')}
          error={errors.maxAmount}
          autoComplete="off"
          inputMode="decimal"
          placeholder="Any"
        />
      </div>
      <div className={styles.actions}>
        <Button variant="secondary" onClick={handleClear}>
          Clear
        </Button>
        <Button type="submit">Apply</Button>
      </div>
    </form>
  )
}

export default ExpenseFilters
