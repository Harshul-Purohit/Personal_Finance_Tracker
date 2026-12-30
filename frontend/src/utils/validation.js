const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const AMOUNT_REGEX = /^\d{1,12}(\.\d{1,2})?$/;

export function validateLoginForm({ email, password }) {
  const errors = {};
  const trimmedEmail = email.trim();

  if (!trimmedEmail) {
    errors.email = 'Email is required';
  } else if (!EMAIL_REGEX.test(trimmedEmail)) {
    errors.email = 'Please enter a valid email address';
  }

  if (!password || !password.trim()) {
    errors.password = 'Password is required';
  }

  return {
    isValid: Object.keys(errors).length === 0,
    errors,
  };
}

export function validateRegisterForm({ name, email, password, confirmPassword }) {
  const errors = {};
  const trimmedName = name.trim();
  const trimmedEmail = email.trim();

  if (!trimmedName) {
    errors.name = 'Name is required';
  } else if (trimmedName.length < 2 || trimmedName.length > 80) {
    errors.name = 'Name must be between 2 and 80 characters';
  }

  if (!trimmedEmail) {
    errors.email = 'Email is required';
  } else if (!EMAIL_REGEX.test(trimmedEmail)) {
    errors.email = 'Please enter a valid email address';
  }

  if (!password || !password.trim()) {
    errors.password = 'Password is required';
  } else if (password.length < 8 || password.length > 72) {
    errors.password = 'Password must be between 8 and 72 characters';
  }

  if (!confirmPassword) {
    errors.confirmPassword = 'Please confirm your password';
  } else if (password !== confirmPassword) {
    errors.confirmPassword = 'Passwords do not match';
  }

  return {
    isValid: Object.keys(errors).length === 0,
    errors,
  };
}

export function validateTransactionForm({ type, amount, category, note, date }) {
  const errors = {};

  if (type !== 'INCOME' && type !== 'EXPENSE') {
    errors.type = 'Transaction type must be INCOME or EXPENSE';
  }

  const rawAmount = amount === null || amount === undefined ? '' : String(amount).trim();
  const numericAmount = Number(rawAmount);
  if (!rawAmount) {
    errors.amount = 'Amount is required';
  } else if (Number.isNaN(numericAmount) || numericAmount <= 0) {
    errors.amount = 'Amount must be greater than zero';
  } else if (!AMOUNT_REGEX.test(rawAmount)) {
    errors.amount = 'Amount must have at most 12 integer digits and 2 decimal places';
  }

  const trimmedCategory = typeof category === 'string' ? category.trim() : '';
  if (!trimmedCategory) {
    errors.category = 'Category is required';
  } else if (trimmedCategory.length > 50) {
    errors.category = 'Category must not exceed 50 characters';
  }

  if (typeof note === 'string' && note.length > 250) {
    errors.note = 'Note must not exceed 250 characters';
  }

  if (!date || typeof date !== 'string' || !/^\d{4}-\d{2}-\d{2}$/.test(date.trim())) {
    errors.date = 'Valid transaction date is required';
  }

  return {
    isValid: Object.keys(errors).length === 0,
    errors,
  };
}

export function validateFilterDates({ startDate, endDate }) {
  if (startDate && endDate && startDate > endDate) {
    return 'Start date cannot be later than end date.';
  }
  return '';
}

export function validateBudgetForm({ category, monthlyLimit, month, year }) {
  const errors = {};

  const trimmedCategory = typeof category === 'string' ? category.trim() : '';
  if (!trimmedCategory) {
    errors.category = 'Category is required';
  } else if (trimmedCategory.length > 50) {
    errors.category = 'Category must not exceed 50 characters';
  }

  const rawLimit =
    monthlyLimit === null || monthlyLimit === undefined ? '' : String(monthlyLimit).trim();
  const numericLimit = Number(rawLimit);
  if (!rawLimit) {
    errors.monthlyLimit = 'Monthly limit is required';
  } else if (Number.isNaN(numericLimit) || numericLimit <= 0) {
    errors.monthlyLimit = 'Monthly limit must be greater than zero';
  } else if (!AMOUNT_REGEX.test(rawLimit)) {
    errors.monthlyLimit = 'Monthly limit must have at most 12 integer digits and 2 decimal places';
  }

  const numericMonth = Number(month);
  if (!Number.isInteger(numericMonth) || numericMonth < 1 || numericMonth > 12) {
    errors.month = 'Month must be between 1 and 12';
  }

  const numericYear = Number(year);
  if (!Number.isInteger(numericYear) || numericYear < 1900 || numericYear > 9999) {
    errors.year = 'Year must be between 1900 and 9999';
  }

  return {
    isValid: Object.keys(errors).length === 0,
    errors,
  };
}
