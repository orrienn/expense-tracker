import client from './client.js'

// Expense endpoints; like categories, the backend only returns/changes the logged-in user's expenses.
// Expense shape: { id, amount, description, date: "2026-11-15", category: { id, name } | null, createdAt }
// Request body: { amount, description, date, categoryId }

// params: filters, sort and page, e.g. { from: '2026-11-01', categoryId: '5', sort: 'amount,asc', page: 0 }
// (built by toApiParams in utils/expenseQuery.js; axios turns them into ?from=...&categoryId=...).
// Returns one page: { content: [expenses], page, size, totalElements, totalPages }
export async function getExpenses(params) {
  const { data } = await client.get('/expenses', { params })
  return data
}

export async function createExpense(expense) {
  const { data } = await client.post('/expenses', expense)
  return data
}

export async function updateExpense(id, expense) {
  const { data } = await client.put(`/expenses/${id}`, expense)
  return data
}

// 204 No Content: nothing to return
export async function deleteExpense(id) {
  await client.delete(`/expenses/${id}`)
}
