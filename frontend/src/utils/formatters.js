const inrFormatter = new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
});

export function formatCurrency(amount, currency = 'INR', locale = 'en-IN') {
  if (amount === null || amount === undefined || amount === '') {
    return '—';
  }

  const numericValue = Number(amount);
  if (Number.isNaN(numericValue)) {
    return '—';
  }

  if (currency === 'INR' && locale === 'en-IN') {
    return inrFormatter.format(numericValue);
  }

  return new Intl.NumberFormat(locale, {
    style: 'currency',
    currency,
  }).format(numericValue);
}

/**
 * Formats an ISO yyyy-MM-dd date string without UTC timezone drift.
 */
export function formatDate(dateString, locale = 'en-IN') {
  if (!dateString || typeof dateString !== 'string') {
    return '—';
  }

  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(dateString.trim());
  if (!match) {
    return dateString;
  }

  const year = Number(match[1]);
  const month = Number(match[2]) - 1;
  const day = Number(match[3]);
  const localDate = new Date(year, month, day);

  if (
    localDate.getFullYear() !== year ||
    localDate.getMonth() !== month ||
    localDate.getDate() !== day
  ) {
    return dateString;
  }

  return new Intl.DateTimeFormat(locale, {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  }).format(localDate);
}

/**
 * Formats an ISO yyyy-MM month string (e.g. "2026-01") into "Jan 2026" without UTC drift.
 */
export function formatYearMonth(yearMonth, locale = 'en-IN') {
  if (!yearMonth || typeof yearMonth !== 'string') {
    return '—';
  }

  const match = /^(\d{4})-(\d{2})$/.exec(yearMonth.trim());
  if (!match) {
    return yearMonth;
  }

  const year = Number(match[1]);
  const month = Number(match[2]) - 1;
  const localDate = new Date(year, month, 1);

  return new Intl.DateTimeFormat(locale, {
    month: 'short',
    year: 'numeric',
  }).format(localDate);
}

/**
 * Formats integer month (1-12) and year into "January 2027".
 */
export function formatMonthYearLabel(month, year, locale = 'en-IN') {
  const m = Number(month);
  const y = Number(year);
  if (!Number.isInteger(m) || !Number.isInteger(y) || m < 1 || m > 12) {
    return '—';
  }

  const localDate = new Date(y, m - 1, 1);
  return new Intl.DateTimeFormat(locale, {
    month: 'long',
    year: 'numeric',
  }).format(localDate);
}
