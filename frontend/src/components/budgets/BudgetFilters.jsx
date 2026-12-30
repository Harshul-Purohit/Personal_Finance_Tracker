import { formatMonthYearLabel } from '../../utils/formatters';

const MONTHS = [
  { value: 1, label: 'January' },
  { value: 2, label: 'February' },
  { value: 3, label: 'March' },
  { value: 4, label: 'April' },
  { value: 5, label: 'May' },
  { value: 6, label: 'June' },
  { value: 7, label: 'July' },
  { value: 8, label: 'August' },
  { value: 9, label: 'September' },
  { value: 10, label: 'October' },
  { value: 11, label: 'November' },
  { value: 12, label: 'December' },
];

export default function BudgetFilters({
  period,
  defaultPeriod,
  isLoading,
  onPeriodChange,
  onReset,
}) {
  const currentYear = defaultPeriod.year;
  const minYear = Math.min(currentYear - 3, period.year);
  const maxYear = Math.max(currentYear + 3, period.year);
  const years = [];
  for (let y = minYear; y <= maxYear; y += 1) {
    years.push(y);
  }

  const isDefaultPeriod =
    period.month === defaultPeriod.month && period.year === defaultPeriod.year;

  return (
    <section
      aria-label="Budget period filter"
      className="rounded-lg border border-slate-200 bg-white p-4"
    >
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div className="flex flex-wrap items-end gap-3">
          <div>
            <label
              htmlFor="budget-filter-month"
              className="block text-xs font-medium text-slate-600 mb-1"
            >
              Month
            </label>
            <select
              id="budget-filter-month"
              value={period.month}
              disabled={isLoading}
              onChange={(event) =>
                onPeriodChange({
                  month: Number(event.target.value),
                  year: period.year,
                })
              }
              className="rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-900 focus:border-slate-900 focus:outline-none disabled:bg-slate-100"
            >
              {MONTHS.map((m) => (
                <option key={m.value} value={m.value}>
                  {m.label}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label
              htmlFor="budget-filter-year"
              className="block text-xs font-medium text-slate-600 mb-1"
            >
              Year
            </label>
            <select
              id="budget-filter-year"
              value={period.year}
              disabled={isLoading}
              onChange={(event) =>
                onPeriodChange({
                  month: period.month,
                  year: Number(event.target.value),
                })
              }
              className="rounded-md border border-slate-300 bg-white px-3 py-1.5 text-sm text-slate-900 focus:border-slate-900 focus:outline-none disabled:bg-slate-100"
            >
              {years.map((y) => (
                <option key={y} value={y}>
                  {y}
                </option>
              ))}
            </select>
          </div>

          {!isDefaultPeriod && (
            <button
              type="button"
              onClick={onReset}
              disabled={isLoading}
              className="rounded-md border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-60 cursor-pointer"
            >
              Current month
            </button>
          )}
        </div>

        <p className="text-xs text-slate-500">
          Showing budgets for{' '}
          <span className="font-medium text-slate-700">
            {formatMonthYearLabel(period.month, period.year)}
          </span>
        </p>
      </div>
    </section>
  );
}
