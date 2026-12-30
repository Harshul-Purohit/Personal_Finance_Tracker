import { describe, expect, it } from 'vitest';
import { formatCurrency, formatDate } from '../utils/formatters';
import { validateFilterDates, validateTransactionForm } from '../utils/validation';

describe('formatters', () => {
  it('formats monetary amounts in INR by default', () => {
    expect(formatCurrency(125000.5)).toBe('₹1,25,000.50');
    expect(formatCurrency('450.00')).toBe('₹450.00');
    expect(formatCurrency(null)).toBe('—');
    expect(formatCurrency(undefined)).toBe('—');
  });

  it('formats yyyy-MM-dd dates safely without UTC day drift', () => {
    const formatted = formatDate('2026-12-28');
    expect(formatted).toContain('28');
    expect(formatted).toContain('2026');
    expect(formatDate('')).toBe('—');
  });
});

describe('transaction validation', () => {
  it('accepts valid transaction payloads', () => {
    const result = validateTransactionForm({
      type: 'EXPENSE',
      amount: '450.00',
      category: 'Food',
      note: 'Dinner',
      date: '2026-12-28',
    });
    expect(result.isValid).toBe(true);
    expect(result.errors).toEqual({});
  });

  it('rejects zero/negative amounts, missing category, too-long note, and invalid date', () => {
    const zeroResult = validateTransactionForm({
      type: 'EXPENSE',
      amount: '0',
      category: '',
      note: 'x'.repeat(251),
      date: '',
    });
    expect(zeroResult.isValid).toBe(false);
    expect(zeroResult.errors.amount).toBe('Amount must be greater than zero');
    expect(zeroResult.errors.category).toBe('Category is required');
    expect(zeroResult.errors.note).toBe('Note must not exceed 250 characters');
    expect(zeroResult.errors.date).toBe('Valid transaction date is required');

    const negativeResult = validateTransactionForm({
      type: 'INCOME',
      amount: '-100',
      category: 'Salary',
      note: '',
      date: '2026-12-28',
    });
    expect(negativeResult.isValid).toBe(false);
    expect(negativeResult.errors.amount).toBe('Amount must be greater than zero');
  });

  it('validates filter startDate <= endDate', () => {
    expect(validateFilterDates({ startDate: '2026-12-28', endDate: '2026-12-01' })).toBe(
      'Start date cannot be later than end date.'
    );
    expect(validateFilterDates({ startDate: '2026-12-01', endDate: '2026-12-28' })).toBe('');
  });
});
