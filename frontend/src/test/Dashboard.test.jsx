import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AppRoutes } from '../App';
import { AuthProvider } from '../context/AuthContext';
import * as authService from '../services/authService';
import * as dashboardService from '../services/dashboardService';
import { setStoredToken } from '../utils/authStorage';

vi.mock('../services/authService', () => ({
  registerUser: vi.fn(),
  loginUser: vi.fn(),
  fetchCurrentUser: vi.fn(),
}));

vi.mock('../services/dashboardService', () => ({
  getDashboardSummary: vi.fn(),
  getCategorySummary: vi.fn(),
  getMonthlySummary: vi.fn(),
}));

function renderDashboard() {
  setStoredToken('valid-jwt-token');
  authService.fetchCurrentUser.mockResolvedValue({
    id: 'user-1',
    name: 'Alice Rivera',
    email: 'alice@example.com',
  });

  return render(
    <MemoryRouter initialEntries={['/dashboard']}>
      <AuthProvider>
        <AppRoutes />
      </AuthProvider>
    </MemoryRouter>
  );
}

describe('Dashboard Page Analytics Flows', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    window.sessionStorage.clear();
  });

  it('loads summary cards, monthly trends, and category breakdown from backend APIs', async () => {
    dashboardService.getDashboardSummary.mockResolvedValueOnce({
      totalIncome: 50000,
      totalExpense: 20000,
      balance: 30000,
      totalTransactions: 25,
      startDate: null,
      endDate: null,
    });
    dashboardService.getMonthlySummary.mockResolvedValueOnce([
      { month: '2026-01', totalIncome: 25000, totalExpense: 12000 },
      { month: '2026-02', totalIncome: 25000, totalExpense: 8000 },
    ]);
    dashboardService.getCategorySummary.mockResolvedValueOnce([
      { category: 'Food', totalAmount: 12000, transactionCount: 15 },
      { category: 'Travel', totalAmount: 8000, transactionCount: 10 },
    ]);

    renderDashboard();

    await waitFor(() => {
      expect(screen.getByText('₹30,000.00')).toBeInTheDocument();
    });
    expect(screen.getByText('₹50,000.00')).toBeInTheDocument();
    expect(screen.getByText('₹20,000.00')).toBeInTheDocument();
    expect(screen.getByText('25')).toBeInTheDocument();
    expect(screen.getByText('Food')).toBeInTheDocument();
    expect(screen.getByText('60.0% · 15 tx')).toBeInTheDocument();
    expect(screen.getByText('₹12,000.00')).toBeInTheDocument();

    const menuToggle = screen.getByRole('button', { name: 'Toggle navigation menu' });
    expect(menuToggle).toHaveAttribute('aria-expanded', 'false');
    fireEvent.click(menuToggle);
    expect(menuToggle).toHaveAttribute('aria-expanded', 'true');
    expect(screen.getByRole('navigation', { name: 'Mobile navigation' })).toBeInTheDocument();
  });

  it('switches between Expense and Income category breakdown without re-fetching summary', async () => {
    dashboardService.getDashboardSummary.mockResolvedValue({
      totalIncome: 50000,
      totalExpense: 20000,
      balance: 30000,
      totalTransactions: 10,
    });
    dashboardService.getMonthlySummary.mockResolvedValue([]);
    dashboardService.getCategorySummary
      .mockResolvedValueOnce([{ category: 'Food', totalAmount: 20000, transactionCount: 8 }])
      .mockResolvedValueOnce([{ category: 'Salary', totalAmount: 50000, transactionCount: 2 }]);

    renderDashboard();

    await waitFor(() => {
      expect(screen.getByText('Food')).toBeInTheDocument();
    });

    fireEvent.click(screen.getByRole('button', { name: /^income$/i }));

    await waitFor(() => {
      expect(screen.getByText('Salary')).toBeInTheDocument();
    });
    expect(dashboardService.getCategorySummary).toHaveBeenLastCalledWith(
      expect.objectContaining({ type: 'INCOME' })
    );
    expect(dashboardService.getDashboardSummary).toHaveBeenCalledTimes(1);
    expect(dashboardService.getMonthlySummary).toHaveBeenCalledTimes(1);
  });

  it('validates and applies custom date range filters and clears back to All Time', async () => {
    dashboardService.getDashboardSummary.mockResolvedValue({
      totalIncome: 0,
      totalExpense: 0,
      balance: 0,
      totalTransactions: 0,
    });
    dashboardService.getMonthlySummary.mockResolvedValue([]);
    dashboardService.getCategorySummary.mockResolvedValue([]);

    renderDashboard();

    await waitFor(() => {
      expect(screen.getByText(/period:/i)).toHaveTextContent('Period: All Time');
    });

    fireEvent.change(screen.getByLabelText(/filter period/i), { target: { value: 'RANGE' } });
    fireEvent.change(screen.getByLabelText(/start date/i), { target: { value: '2026-12-31' } });
    fireEvent.change(screen.getByLabelText(/end date/i), { target: { value: '2026-01-01' } });
    fireEvent.click(screen.getByRole('button', { name: /^apply$/i }));

    expect(screen.getByText('Start date cannot be later than end date.')).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText(/start date/i), { target: { value: '2026-01-01' } });
    fireEvent.change(screen.getByLabelText(/end date/i), { target: { value: '2026-12-31' } });
    fireEvent.click(screen.getByRole('button', { name: /^apply$/i }));

    await waitFor(() => {
      expect(dashboardService.getDashboardSummary).toHaveBeenLastCalledWith({
        startDate: '2026-01-01',
        endDate: '2026-12-31',
      });
    });

    fireEvent.click(screen.getByRole('button', { name: /clear filters/i }));

    await waitFor(() => {
      expect(screen.getByText(/period:/i)).toHaveTextContent('Period: All Time');
    });
  });

  it('renders empty states and handles API errors with retry', async () => {
    dashboardService.getDashboardSummary
      .mockRejectedValueOnce({ message: 'Network Error' })
      .mockResolvedValueOnce({
        totalIncome: 0,
        totalExpense: 0,
        balance: 0,
        totalTransactions: 0,
      });
    dashboardService.getMonthlySummary.mockResolvedValue([]);
    dashboardService.getCategorySummary.mockResolvedValue([]);

    renderDashboard();

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent(/unable to connect to the server/i);
    });

    fireEvent.click(screen.getByRole('button', { name: /retry/i }));

    await waitFor(() => {
      expect(screen.getAllByText('₹0.00')).toHaveLength(3);
    });
    expect(
      screen.getByText(/no monthly transaction data available for the selected period/i)
    ).toBeInTheDocument();
    expect(
      screen.getByText(/no expense categories recorded for the selected period/i)
    ).toBeInTheDocument();
  });
});
