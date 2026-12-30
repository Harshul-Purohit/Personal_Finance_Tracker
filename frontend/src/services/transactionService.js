import api from './api';

/**
 * Builds query params matching GET /api/transactions backend parameters,
 * omitting blank or unset filters.
 */
function buildTransactionParams(filters = {}) {
  const params = {};

  if (filters.type === 'INCOME' || filters.type === 'EXPENSE') {
    params.type = filters.type;
  }
  if (filters.category && filters.category.trim()) {
    params.category = filters.category.trim();
  }
  if (filters.startDate) {
    params.startDate = filters.startDate;
  }
  if (filters.endDate) {
    params.endDate = filters.endDate;
  }
  if (filters.sortBy) {
    params.sortBy = filters.sortBy;
  }
  if (filters.sortDir) {
    params.sortDir = filters.sortDir;
  }

  return params;
}

export async function getTransactions(filters = {}) {
  const response = await api.get('/transactions', {
    params: buildTransactionParams(filters),
  });
  return response.data;
}

export async function getTransactionById(id) {
  const response = await api.get(`/transactions/${id}`);
  return response.data;
}

export async function createTransaction({ type, amount, category, note, date }) {
  const response = await api.post('/transactions', {
    type,
    amount: Number(amount),
    category: category.trim(),
    note: note && note.trim() ? note.trim() : null,
    date,
  });
  return response.data;
}

export async function updateTransaction(id, { type, amount, category, note, date }) {
  const response = await api.put(`/transactions/${id}`, {
    type,
    amount: Number(amount),
    category: category.trim(),
    note: note && note.trim() ? note.trim() : null,
    date,
  });
  return response.data;
}

export async function deleteTransaction(id) {
  await api.delete(`/transactions/${id}`);
}
