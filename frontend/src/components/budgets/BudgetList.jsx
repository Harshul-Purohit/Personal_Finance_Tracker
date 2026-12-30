import { formatMonthYearLabel } from '../../utils/formatters';
import BudgetCard from './BudgetCard';

export default function BudgetList({
  budgets,
  period,
  isLoading,
  onAdd,
  onEdit,
  onDelete,
}) {
  if (isLoading) {
    return (
      <div
        role="status"
        aria-label="Loading budgets"
        className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4"
      >
        <span className="sr-only">Loading budgets...</span>
        {[1, 2, 3].map((item) => (
          <div
            key={item}
            className="rounded-lg border border-slate-200 bg-white p-5 space-y-4 animate-pulse"
          >
            <div className="flex items-center justify-between">
              <div className="h-4 w-28 bg-slate-200 rounded" />
              <div className="h-4 w-12 bg-slate-100 rounded" />
            </div>
            <div className="h-2.5 w-full bg-slate-100 rounded-full" />
            <div className="grid grid-cols-3 gap-2">
              <div className="h-6 bg-slate-100 rounded" />
              <div className="h-6 bg-slate-100 rounded" />
              <div className="h-6 bg-slate-100 rounded" />
            </div>
          </div>
        ))}
      </div>
    );
  }

  if (!budgets.length) {
    return (
      <div className="rounded-lg border border-slate-200 bg-white px-6 py-12 text-center space-y-3">
        <p className="text-sm font-medium text-slate-900">
          No budgets set for {formatMonthYearLabel(period.month, period.year)}.
        </p>
        <p className="text-xs text-slate-500">
          Create a category spending limit to track expenses for this month.
        </p>
        <div>
          <button
            type="button"
            onClick={onAdd}
            className="rounded-md border border-slate-300 bg-white px-3.5 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 cursor-pointer"
          >
            Add Budget
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
      {budgets.map((budget) => (
        <BudgetCard
          key={budget.budgetId}
          budget={budget}
          onEdit={onEdit}
          onDelete={onDelete}
        />
      ))}
    </div>
  );
}
