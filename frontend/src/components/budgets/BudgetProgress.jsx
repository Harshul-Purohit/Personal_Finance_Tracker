import { formatCurrency } from '../../utils/formatters';

export const BUDGET_NEAR_LIMIT_THRESHOLD = 80;
export const BUDGET_EXCEEDED_THRESHOLD = 100;

const STATUS_META = {
  UNDER_BUDGET: {
    label: 'Under Budget',
    badgeClass: 'bg-emerald-50 text-emerald-700 border-emerald-200',
    barClass: 'bg-emerald-600',
    remainingClass: 'text-slate-900',
  },
  NEAR_LIMIT: {
    label: 'Near Limit',
    badgeClass: 'bg-amber-50 text-amber-800 border-amber-200',
    barClass: 'bg-amber-500',
    remainingClass: 'text-amber-700',
  },
  EXCEEDED: {
    label: 'Exceeded',
    badgeClass: 'bg-red-50 text-red-700 border-red-200',
    barClass: 'bg-red-600',
    remainingClass: 'text-red-700',
  },
};

export function resolveBudgetStatus(status, utilizationPercentage) {
  if (status && STATUS_META[status]) {
    return status;
  }
  const pct = Number(utilizationPercentage ?? 0);
  if (pct >= BUDGET_EXCEEDED_THRESHOLD) {
    return 'EXCEEDED';
  }
  if (pct >= BUDGET_NEAR_LIMIT_THRESHOLD) {
    return 'NEAR_LIMIT';
  }
  return 'UNDER_BUDGET';
}

function formatUtilization(value) {
  const numeric = Number(value ?? 0);
  const formatted = new Intl.NumberFormat('en-IN', {
    minimumFractionDigits: 0,
    maximumFractionDigits: 2,
  }).format(Number.isFinite(numeric) ? numeric : 0);
  return `${formatted}%`;
}

export default function BudgetProgress({
  category,
  monthlyLimit,
  spentAmount,
  remainingAmount,
  utilizationPercentage,
  status,
}) {
  const numericPct = Math.max(0, Number(utilizationPercentage ?? 0));
  const barWidth = Math.min(numericPct, 100);
  const resolvedStatus = resolveBudgetStatus(status, numericPct);
  const meta = STATUS_META[resolvedStatus];
  const remainingNumeric = Number(remainingAmount ?? 0);

  return (
    <div className="space-y-3">
      <div className="flex items-center justify-between gap-2">
        <span
          className={`inline-flex items-center rounded-md border px-2 py-0.5 text-xs font-medium ${meta.badgeClass}`}
        >
          {meta.label}
        </span>
        <span className="text-xs font-semibold text-slate-700 tabular-nums">
          {formatUtilization(numericPct)} used
        </span>
      </div>

      <div
        className="h-2.5 w-full overflow-hidden rounded-full bg-slate-100 border border-slate-200"
        role="progressbar"
        aria-label={`${category} budget utilization`}
        aria-valuenow={Math.round(numericPct)}
        aria-valuemin={0}
        aria-valuemax={100}
      >
        <div
          className={`h-full transition-all duration-200 ${meta.barClass}`}
          style={{ width: `${barWidth}%` }}
        />
      </div>

      <dl className="grid grid-cols-3 gap-2 pt-1 text-xs">
        <div>
          <dt className="text-slate-500">Limit</dt>
          <dd className="mt-0.5 font-medium text-slate-900 tabular-nums break-words">
            {formatCurrency(monthlyLimit)}
          </dd>
        </div>
        <div>
          <dt className="text-slate-500">Spent</dt>
          <dd className="mt-0.5 font-medium text-slate-900 tabular-nums break-words">
            {formatCurrency(spentAmount)}
          </dd>
        </div>
        <div>
          <dt className="text-slate-500">
            {remainingNumeric < 0 ? 'Over by' : 'Remaining'}
          </dt>
          <dd className={`mt-0.5 font-semibold tabular-nums break-words ${meta.remainingClass}`}>
            {formatCurrency(Math.abs(remainingNumeric))}
          </dd>
        </div>
      </dl>
    </div>
  );
}
