import { fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AppRoutes } from '../App';
import { AuthProvider } from '../context/AuthContext';
import * as authService from '../services/authService';
import * as budgetService from '../services/budgetService';
import { setStoredToken } from '../utils/authStorage';
import { formatMonthYearLabel } from '../utils/formatters';

vi.mock('../services/authService', () => ({
  registerUser: vi.fn(),
  loginUser: vi.fn(),
  fetchCurrentUser: vi.fn(),
}));

vi.mock('../services/budgetService', () => ({
  getBudgets: vi.fn(),
  getBudgetStatus: vi.fn(),
  getBudgetById: vi.fn(),
  createBudget: vi.fn(),
  updateBudget: vi.fn(),
  deleteBudget: vi.fn(),
}));

const sampleStatuses = [
  {
    budgetId: 'b-1',
    category: 'Food',
    monthlyLimit: 10000,
    spentAmount: 7500,
    remainingAmount: 2500,
    utilizationPercentage: 75,
    status: 'UNDER_BUDGET',
    month: 12,
    year: 2026,
  },
  {
    budgetId: 'b-2',
    category: 'Travel',
    monthlyLimit: 5000,
    spentAmount: 4250,
    remainingAmount: 750,
    utilizationPercentage: 85,
    status: 'NEAR_LIMIT',
    month: 12,
    year: 2026,
  },
  {
    budgetId: 'b-3',
    category: 'Shopping',
    monthlyLimit: 4000,
    spentAmount: 4800,
    remainingAmount: -800,
    utilizationPercentage: 120,
    status: 'EXCEEDED',
    month: 12,
    year: 2026,
  },
];

function renderBudgetsRoute() {
  setStoredToken('valid-jwt-token');
  authService.fetchCurrentUser.mockResolvedValue({
    id: 'user-1',
    name: 'Alice Rivera',
    email: 'alice@example.com',
  });

  return render(
    <MemoryRouter initialEntries={['/budgets']}>
      <AuthProvider>
        <AppRoutes />
      </AuthProvider>
    </MemoryRouter>
  );
}

describe('Budgets Page Integration Flows', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    window.sessionStorage.clear();
  });

  it('loads overview totals, progress bars, and backend statuses for the selected month', async () => {
    budgetService.getBudgetStatus.mockResolvedValueOnce(sampleStatuses);

    renderBudgetsRoute();

    await waitFor(() => {
      expect(screen.getByText('Food')).toBeInTheDocument();
    });

    expect(screen.getByText('3')).toBeInTheDocument();
    expect(screen.getByText('₹19,000.00')).toBeInTheDocument();
    expect(screen.getByText('₹16,550.00')).toBeInTheDocument();
    expect(screen.getByText('₹2,450.00')).toBeInTheDocument();

    expect(screen.getByText('Under Budget')).toBeInTheDocument();
    expect(screen.getByText('75% used')).toBeInTheDocument();
    expect(screen.getByText('Near Limit')).toBeInTheDocument();
    expect(screen.getByText('85% used')).toBeInTheDocument();
    expect(screen.getByText('Exceeded')).toBeInTheDocument();
    expect(screen.getByText('120% used')).toBeInTheDocument();

    const foodBar = screen.getByRole('progressbar', { name: 'Food budget utilization' });
    expect(foodBar).toHaveAttribute('aria-valuenow', '75');
    const shoppingBar = screen.getByRole('progressbar', { name: 'Shopping budget utilization' });
    expect(shoppingBar).toHaveAttribute('aria-valuenow', '120');
  });

  it('validates form inputs, handles duplicate conflict error, and creates a budget', async () => {
    budgetService.getBudgetStatus.mockResolvedValueOnce([]);
    budgetService.createBudget
      .mockRejectedValueOnce({
        response: {
          status: 409,
          data: { message: 'A budget already exists for this category, month, and year' },
        },
      })
      .mockResolvedValueOnce({
        id: 'b-99',
        category: 'Groceries',
        monthlyLimit: 6000,
        month: 12,
        year: 2026,
      });
    budgetService.getBudgetStatus.mockResolvedValue([
      {
        budgetId: 'b-99',
        category: 'Groceries',
        monthlyLimit: 6000,
        spentAmount: 0,
        remainingAmount: 6000,
        utilizationPercentage: 0,
        status: 'UNDER_BUDGET',
        month: 12,
        year: 2026,
      },
    ]);

    renderBudgetsRoute();

    await waitFor(() => {
      expect(screen.getByText(/no budgets set for/i)).toBeInTheDocument();
    });

    fireEvent.click(screen.getAllByRole('button', { name: 'Add Budget' })[0]);
    const dialog = screen.getByRole('dialog');

    fireEvent.click(within(dialog).getByRole('button', { name: 'Save Budget' }));
    expect(await within(dialog).findByText('Category is required')).toBeInTheDocument();
    expect(within(dialog).getByText('Monthly limit is required')).toBeInTheDocument();
    expect(budgetService.createBudget).not.toHaveBeenCalled();

    fireEvent.change(within(dialog).getByLabelText('Category'), { target: { value: 'Groceries' } });
    fireEvent.change(within(dialog).getByLabelText('Monthly Limit (INR)'), {
      target: { value: '6000' },
    });

    fireEvent.click(within(dialog).getByRole('button', { name: 'Save Budget' }));
    expect(
      await within(dialog).findByText('A budget already exists for this category, month, and year')
    ).toBeInTheDocument();

    fireEvent.click(within(dialog).getByRole('button', { name: 'Save Budget' }));
    await waitFor(() => {
      expect(screen.getByText('Budget created successfully.')).toBeInTheDocument();
    });
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('edits and deletes a budget with confirmation dialog', async () => {
    budgetService.getBudgetStatus
      .mockResolvedValueOnce([sampleStatuses[0]])
      .mockResolvedValueOnce([
        {
          ...sampleStatuses[0],
          monthlyLimit: 12000,
          remainingAmount: 4500,
          utilizationPercentage: 62.5,
        },
      ])
      .mockResolvedValueOnce([]);
    budgetService.updateBudget.mockResolvedValueOnce({
      id: 'b-1',
      category: 'Food',
      monthlyLimit: 12000,
      month: 12,
      year: 2026,
    });
    budgetService.deleteBudget.mockResolvedValueOnce();

    renderBudgetsRoute();

    await waitFor(() => {
      expect(screen.getByText('Food')).toBeInTheDocument();
    });

    fireEvent.click(screen.getByRole('button', { name: 'Edit Food budget' }));
    const editDialog = screen.getByRole('dialog');
    const limitInput = within(editDialog).getByLabelText('Monthly Limit (INR)');
    expect(limitInput.value).toBe('10000');

    fireEvent.change(limitInput, { target: { value: '12000' } });
    fireEvent.click(within(editDialog).getByRole('button', { name: 'Save Changes' }));

    await waitFor(() => {
      expect(budgetService.updateBudget).toHaveBeenCalledWith(
        'b-1',
        expect.objectContaining({
          category: 'Food',
          monthlyLimit: '12000',
        })
      );
    });
    expect(await screen.findByText('Budget updated successfully.')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Delete Food budget' }));
    const deleteDialog = screen.getByRole('dialog');
    expect(within(deleteDialog).getByText('Delete Budget')).toBeInTheDocument();

    fireEvent.click(within(deleteDialog).getByRole('button', { name: 'Delete' }));
    await waitFor(() => {
      expect(budgetService.deleteBudget).toHaveBeenCalledWith('b-1');
    });
    expect(await screen.findByText('Budget deleted successfully.')).toBeInTheDocument();
  });

  it('refetches when month/year filter changes and recovers via Retry on API error', async () => {
    budgetService.getBudgetStatus
      .mockRejectedValueOnce({
        response: { status: 500, data: {} },
      })
      .mockResolvedValueOnce([sampleStatuses[0]])
      .mockResolvedValue([]);

    renderBudgetsRoute();

    expect(
      await screen.findByText('An unexpected server error occurred. Please try again.')
    ).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Retry' }));
    await waitFor(() => {
      expect(screen.getByText('Food')).toBeInTheDocument();
    });

    const now = new Date();
    const currentMonth = now.getMonth() + 1;
    const currentYear = now.getFullYear();
    const nextMonth = currentMonth === 12 ? 1 : currentMonth + 1;
    const nextYear = currentYear + 1;

    fireEvent.change(screen.getByLabelText('Year'), { target: { value: String(nextYear) } });
    await waitFor(() => {
      expect(budgetService.getBudgetStatus).toHaveBeenLastCalledWith({
        month: currentMonth,
        year: nextYear,
      });
    });

    fireEvent.change(screen.getByLabelText('Month'), { target: { value: String(nextMonth) } });

    await waitFor(() => {
      expect(budgetService.getBudgetStatus).toHaveBeenLastCalledWith({
        month: nextMonth,
        year: nextYear,
      });
    });
    const expectedLabel = formatMonthYearLabel(nextMonth, nextYear);
    expect(await screen.findByText(`No budgets set for ${expectedLabel}.`)).toBeInTheDocument();
  });
});
