import { describe, expect, it } from 'vitest';
import { parseApiError } from '../utils/errorParser';

describe('parseApiError', () => {
  it('handles unreachable backend network errors', () => {
    const parsed = parseApiError({ message: 'Network Error' });
    expect(parsed.status).toBe(0);
    expect(parsed.message).toContain('Unable to connect to the server');
  });

  it('handles timeouts', () => {
    const parsed = parseApiError({ code: 'ECONNABORTED' });
    expect(parsed.message).toContain('timed out');
  });

  it('extracts backend validation fieldErrors and message', () => {
    const parsed = parseApiError({
      response: {
        status: 400,
        data: {
          message: 'Validation failed',
          fieldErrors: { email: 'Email must be valid' },
        },
      },
    });
    expect(parsed.status).toBe(400);
    expect(parsed.message).toBe('Validation failed');
    expect(parsed.fieldErrors.email).toBe('Email must be valid');
  });

  it('hides raw 500 details behind a safe message', () => {
    const parsed = parseApiError({
      response: {
        status: 500,
        data: { message: 'Internal NullPointerException at line 42' },
      },
    });
    expect(parsed.status).toBe(500);
    expect(parsed.message).toBe('An unexpected server error occurred. Please try again.');
  });
});
