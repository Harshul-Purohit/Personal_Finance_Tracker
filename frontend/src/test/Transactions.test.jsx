import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AppRoutes } from '../App';
import { AuthProvider } from '../context/AuthContext';
import * as authService from '../services/authService';
import * as transactionService from '../services/transactionService';
import { setStoredToken } from '../utils/authStorage';

vi.mock('../services/authService', () => ({
  registerUser: vi.fn(),
  loginUser: vi.fn(),
  fetchCurrentUser: vi.fn(),
}));

vi.mock('../services/transactionService', () => ({
  getTransactions: vi.fn(),
  getTransactionById: vi.fn(),
  createTransaction: vi.fn(),
  updateTransaction: vi.fn(),
  deleteTransaction: vi.fn(),
}));

const sampleTransactions = [
  {
    id: 'tx-1',
    type: 'EXPENSE',
    amount: 450.0,
    category: 'Food',
    note: 'Dinner',
    date: '2026-12-28',
  },
  {
    id: 'tx-2',
    type: 'INCOME',
    amount: 50000.0,
    category: 'Salary',
    note: 'December salary',
    date: '2026-12-01',
  },
];

function renderTransactionsRoute() {
  setStoredToken('valid-jwt-token');
  authService.fetchCurrentUser.mockResolvedValue({
    id: 'user-1',
    name: 'Alice Rivera',
    email: 'alice@example.com',
  });

  return render(
    <MemoryRouter initialEntries={['/transactions']}>
      <AuthProvider>
        <AppRoutes />
      </AuthProvider>
    </MemoryRouter>
  );
}

describe('Transactions Page Integration Flows', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    window.sessionStorage.clear();
  });

  it('redirects unauthenticated users from /transactions to /login', async () => {
    render(
      <MemoryRouter initialEntries={['/transactions']}>
        <AuthProvider>
          <AppRoutes />
        </AuthProvider>
      </MemoryRouter>
    );

    await waitFor(() => {
      expect(screen.getByRole('heading', { name: /sign in to your account/i })).toBeInTheDocument();
    });
    expect(transactionService.getTransactions).not.toHaveBeenCalled();
  });

  it('loads and displays transactions in INR currency format', async () => {
    transactionService.getTransactions.mockResolvedValueOnce(sampleTransactions);

    renderTransactionsRoute();

    await waitFor(() => {
      expect(screen.getAllByText('Food').length).toBeGreaterThan(0);
    });
    expect(screen.getAllByText('-₹450.00').length).toBeGreaterThan(0);
    expect(screen.getAllByText('+₹50,000.00').length).toBeGreaterThan(0);
  });

  it('validates form inputs and creates income and expense transactions', async () => {
    transactionService.getTransactions.mockResolvedValue([]);
    transactionService.createTransaction
      .mockResolvedValueOnce({
        id: 'tx-3',
        type: 'INCOME',
        amount: 2500,
        category: 'Freelance',
        note: 'Logo design',
        date: '2026-12-29',
      })
      .mockResolvedValueOnce({
        id: 'tx-4',
        type: 'EXPENSE',
        amount: 320,
        category: 'Transport',
        note: null,
        date: '2026-12-30',
      });

    renderTransactionsRoute();

    await waitFor(() => {
      expect(screen.getByText(/no transactions recorded yet/i)).toBeInTheDocument();
    });

    fireEvent.click(screen.getByRole('button', { name: /add transaction/i }));
    let dialog = within(screen.getByRole('dialog'));
    fireEvent.change(dialog.getByLabelText(/amount \(inr\)/i), { target: { value: '0' } });
    fireEvent.click(dialog.getByRole('button', { name: /^add transaction$/i }));

    expect(dialog.getByText('Amount must be greater than zero')).toBeInTheDocument();
    expect(dialog.getByText('Category is required')).toBeInTheDocument();
    expect(transactionService.createTransaction).not.toHaveBeenCalled();

    // Create INCOME
    fireEvent.change(dialog.getByLabelText(/^type$/i), { target: { value: 'INCOME' } });
    fireEvent.change(dialog.getByLabelText(/amount \(inr\)/i), { target: { value: '2500' } });
    fireEvent.change(dialog.getByLabelText(/^category$/i), { target: { value: 'Freelance' } });
    fireEvent.change(dialog.getByLabelText(/^date$/i), { target: { value: '2026-12-29' } });
    fireEvent.change(dialog.getByLabelText(/^note/i), { target: { value: 'Logo design' } });
    fireEvent.click(dialog.getByRole('button', { name: /^add transaction$/i }));

    await waitFor(() => {
      expect(transactionService.createTransaction).toHaveBeenCalledWith(
        expect.objectContaining({ type: 'INCOME', amount: '2500', category: 'Freelance' })
      );
    });
    await waitFor(() => {
      expect(screen.getByText('Transaction added successfully.')).toBeInTheDocument();
    });

    // Create EXPENSE
    fireEvent.click(screen.getByRole('button', { name: /add transaction/i }));
    dialog = within(screen.getByRole('dialog'));
    fireEvent.change(dialog.getByLabelText(/^type$/i), { target: { value: 'EXPENSE' } });
    fireEvent.change(dialog.getByLabelText(/amount \(inr\)/i), { target: { value: '320' } });
    fireEvent.change(dialog.getByLabelText(/^category$/i), { target: { value: 'Transport' } });
    fireEvent.change(dialog.getByLabelText(/^date$/i), { target: { value: '2026-12-30' } });
    fireEvent.click(dialog.getByRole('button', { name: /^add transaction$/i }));

    await waitFor(() => {
      expect(transactionService.createTransaction).toHaveBeenCalledWith(
        expect.objectContaining({ type: 'EXPENSE', amount: '320', category: 'Transport' })
      );
    });
  });

  it('edits an existing transaction via PUT', async () => {
    transactionService.getTransactions.mockResolvedValue([sampleTransactions[0]]);
    transactionService.updateTransaction.mockResolvedValueOnce({
      ...sampleTransactions[0],
      amount: 525,
      category: 'Dining Out',
    });

    renderTransactionsRoute();

    await waitFor(() => {
      expect(screen.getAllByText('Food').length).toBeGreaterThan(0);
    });

    fireEvent.click(screen.getAllByRole('button', { name: /edit food transaction/i })[0]);

    const dialog = within(screen.getByRole('dialog'));
    expect(dialog.getByRole('heading', { name: /edit transaction/i })).toBeInTheDocument();
    expect(dialog.getByLabelText(/amount \(inr\)/i)).toHaveValue(450);

    fireEvent.change(dialog.getByLabelText(/amount \(inr\)/i), { target: { value: '525' } });
    fireEvent.change(dialog.getByLabelText(/^category$/i), { target: { value: 'Dining Out' } });
    fireEvent.click(dialog.getByRole('button', { name: /save changes/i }));

    await waitFor(() => {
      expect(transactionService.updateTransaction).toHaveBeenCalledWith(
        'tx-1',
        expect.objectContaining({ amount: '525', category: 'Dining Out' })
      );
    });
    await waitFor(() => {
      expect(screen.getByText('Transaction updated successfully.')).toBeInTheDocument();
    });
  });

  it('requires confirmation before deleting a transaction', async () => {
    transactionService.getTransactions.mockResolvedValueOnce([sampleTransactions[0]]);
    transactionService.deleteTransaction.mockResolvedValueOnce();

    renderTransactionsRoute();

    await waitFor(() => {
      expect(screen.getAllByText('Food').length).toBeGreaterThan(0);
    });

    fireEvent.click(screen.getAllByRole('button', { name: /delete food transaction/i })[0]);
    expect(screen.getByRole('heading', { name: /delete transaction/i })).toBeInTheDocument();

    // Cancel keeps transaction
    fireEvent.click(screen.getByRole('button', { name: /^cancel$/i }));
    expect(transactionService.deleteTransaction).not.toHaveBeenCalled();

    // Confirm deletes transaction
    fireEvent.click(screen.getAllByRole('button', { name: /delete food transaction/i })[0]);
    fireEvent.click(screen.getByRole('button', { name: /^delete$/i }));

    await waitFor(() => {
      expect(transactionService.deleteTransaction).toHaveBeenCalledWith('tx-1');
    });
    await waitFor(() => {
      expect(screen.getByText('Transaction deleted successfully.')).toBeInTheDocument();
    });
  });

  it('applies combined filters, shows filtered empty state, and clears filters', async () => {
    transactionService.getTransactions
      .mockResolvedValueOnce(sampleTransactions)
      .mockResolvedValueOnce([])
      .mockResolvedValueOnce(sampleTransactions);

    renderTransactionsRoute();

    await waitFor(() => {
      expect(screen.getAllByText('Food').length).toBeGreaterThan(0);
    });

    fireEvent.change(screen.getByLabelText(/^type$/i), { target: { value: 'EXPENSE' } });
    fireEvent.change(screen.getByLabelText(/^category$/i), { target: { value: 'Travel' } });
    fireEvent.change(screen.getByLabelText(/start date/i), { target: { value: '2026-12-01' } });
    fireEvent.change(screen.getByLabelText(/end date/i), { target: { value: '2026-12-28' } });
    fireEvent.click(screen.getByRole('button', { name: /apply filters/i }));

    await waitFor(() => {
      expect(transactionService.getTransactions).toHaveBeenLastCalledWith(
        expect.objectContaining({
          type: 'EXPENSE',
          category: 'Travel',
          startDate: '2026-12-01',
          endDate: '2026-12-28',
        })
      );
    });
    await waitFor(() => {
      expect(screen.getByText(/no transactions match the applied filters/i)).toBeInTheDocument();
    });

    fireEvent.click(screen.getAllByRole('button', { name: /clear filters/i })[0]);

    await waitFor(() => {
      expect(screen.getAllByText('Food').length).toBeGreaterThan(0);
    });
  });

  it('displays API errors cleanly and allows retry', async () => {
    transactionService.getTransactions
      .mockRejectedValueOnce({ message: 'Network Error' })
      .mockResolvedValueOnce([sampleTransactions[0]]);

    renderTransactionsRoute();

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent(/unable to connect to the server/i);
    });

    fireEvent.click(screen.getByRole('button', { name: /retry/i }));

    await waitFor(() => {
      expect(screen.getAllByText('Food').length).toBeGreaterThan(0);
    });
  });
});
