import { describe, expect, it } from 'vitest';
import { validateBudgetForm, validateLoginForm, validateRegisterForm } from '../utils/validation';

describe('validateLoginForm', () => {
  it('accepts valid credentials', () => {
    const result = validateLoginForm({
      email: 'alice@example.com',
      password: 'StrongPassword123',
    });
    expect(result.isValid).toBe(true);
    expect(result.errors).toEqual({});
  });

  it('rejects invalid email and missing password', () => {
    const result = validateLoginForm({
      email: 'not-an-email',
      password: '   ',
    });
    expect(result.isValid).toBe(false);
    expect(result.errors.email).toBe('Please enter a valid email address');
    expect(result.errors.password).toBe('Password is required');
  });
});

describe('validateRegisterForm', () => {
  it('accepts valid registration data', () => {
    const result = validateRegisterForm({
      name: 'Alice Rivera',
      email: 'alice@example.com',
      password: 'StrongPassword123',
      confirmPassword: 'StrongPassword123',
    });
    expect(result.isValid).toBe(true);
    expect(result.errors).toEqual({});
  });

  it('validates name length, email, password length, and password confirmation', () => {
    const result = validateRegisterForm({
      name: 'A',
      email: 'bad',
      password: 'short',
      confirmPassword: 'different',
    });
    expect(result.isValid).toBe(false);
    expect(result.errors.name).toBe('Name must be between 2 and 80 characters');
    expect(result.errors.email).toBe('Please enter a valid email address');
    expect(result.errors.password).toBe('Password must be between 8 and 72 characters');
    expect(result.errors.confirmPassword).toBe('Passwords do not match');
  });
});

describe('validateBudgetForm', () => {
  it('accepts valid budget inputs', () => {
    const result = validateBudgetForm({
      category: 'Food',
      monthlyLimit: '10000.00',
      month: '1',
      year: '2027',
    });
    expect(result.isValid).toBe(true);
    expect(result.errors).toEqual({});
  });

  it('rejects empty category, non-positive limit, invalid month, and invalid year', () => {
    const result = validateBudgetForm({
      category: '  ',
      monthlyLimit: '0',
      month: '13',
      year: '1800',
    });
    expect(result.isValid).toBe(false);
    expect(result.errors.category).toBe('Category is required');
    expect(result.errors.monthlyLimit).toBe('Monthly limit must be greater than zero');
    expect(result.errors.month).toBe('Month must be between 1 and 12');
    expect(result.errors.year).toBe('Year must be between 1900 and 9999');
  });
});
