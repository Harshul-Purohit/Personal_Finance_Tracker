import api from './api';

function buildDateRangeParams({ startDate, endDate } = {}) {
  const params = {};
  if (startDate) {
    params.startDate = startDate;
  }
  if (endDate) {
    params.endDate = endDate;
  }
  return params;
}

export async function getDashboardSummary({ startDate, endDate } = {}) {
  const response = await api.get('/dashboard/summary', {
    params: buildDateRangeParams({ startDate, endDate }),
  });
  return response.data;
}

export async function getCategorySummary({ type, startDate, endDate } = {}) {
  const params = buildDateRangeParams({ startDate, endDate });
  if (type === 'INCOME' || type === 'EXPENSE') {
    params.type = type;
  }
  const response = await api.get('/dashboard/categories', { params });
  return response.data;
}

export async function getMonthlySummary({ year, startDate, endDate } = {}) {
  const params = {};
  if (year) {
    params.year = Number(year);
  } else {
    if (startDate) {
      params.startDate = startDate;
    }
    if (endDate) {
      params.endDate = endDate;
    }
  }
  const response = await api.get('/dashboard/monthly', { params });
  return response.data;
}
