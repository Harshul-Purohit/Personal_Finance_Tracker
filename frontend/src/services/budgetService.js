import api from './api';

function buildPeriodParams({ month, year } = {}) {
  const params = {};
  if (month !== undefined && month !== null && month !== '') {
    params.month = Number(month);
  }
  if (year !== undefined && year !== null && year !== '') {
    params.year = Number(year);
  }
  return params;
}

export async function getBudgets({ month, year } = {}) {
  const response = await api.get('/budgets', {
    params: buildPeriodParams({ month, year }),
  });
  return response.data;
}

export async function getBudgetStatus({ month, year } = {}) {
  const response = await api.get('/budgets/status', {
    params: buildPeriodParams({ month, year }),
  });
  return response.data;
}

export async function getBudgetById(id) {
  const response = await api.get(`/budgets/${id}`);
  return response.data;
}

export async function createBudget({ category, monthlyLimit, month, year }) {
  const response = await api.post('/budgets', {
    category: category.trim(),
    monthlyLimit: Number(monthlyLimit),
    month: Number(month),
    year: Number(year),
  });
  return response.data;
}

export async function updateBudget(id, { category, monthlyLimit, month, year }) {
  const response = await api.put(`/budgets/${id}`, {
    category: category.trim(),
    monthlyLimit: Number(monthlyLimit),
    month: Number(month),
    year: Number(year),
  });
  return response.data;
}

export async function deleteBudget(id) {
  await api.delete(`/budgets/${id}`);
}
