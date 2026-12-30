import { Pencil, Trash2 } from 'lucide-react';
import { formatMonthYearLabel } from '../../utils/formatters';
import BudgetProgress from './BudgetProgress';

export default function BudgetCard({ budget, onEdit, onDelete }) {
  return (
    <article className="rounded-lg border border-slate-200 bg-white p-5 space-y-4">
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <h3 className="text-base font-semibold text-slate-900 truncate">
            {budget.category}
          </h3>
          <p className="text-xs text-slate-500">
            {formatMonthYearLabel(budget.month, budget.year)}
          </p>
        </div>

        <div className="flex items-center gap-1 shrink-0">
          <button
            type="button"
            onClick={() => onEdit(budget)}
            aria-label={`Edit ${budget.category} budget`}
            className="rounded-md p-1.5 text-slate-500 hover:bg-slate-100 hover:text-slate-800 cursor-pointer"
          >
            <Pencil className="w-4 h-4" />
          </button>
          <button
            type="button"
            onClick={() => onDelete(budget)}
            aria-label={`Delete ${budget.category} budget`}
            className="rounded-md p-1.5 text-slate-500 hover:bg-red-50 hover:text-red-600 cursor-pointer"
          >
            <Trash2 className="w-4 h-4" />
          </button>
        </div>
      </div>

      <BudgetProgress
        category={budget.category}
        monthlyLimit={budget.monthlyLimit}
        spentAmount={budget.spentAmount}
        remainingAmount={budget.remainingAmount}
        utilizationPercentage={budget.utilizationPercentage}
        status={budget.status}
      />
    </article>
  );
}
