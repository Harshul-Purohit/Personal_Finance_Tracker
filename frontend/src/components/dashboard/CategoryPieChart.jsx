import { Cell, Pie, PieChart, ResponsiveContainer, Tooltip } from 'recharts';
import { formatCurrency } from '../../utils/formatters';
import AlertMessage from '../common/AlertMessage';

const CHART_COLORS = [
  '#0f172a',
  '#334155',
  '#0369a1',
  '#047857',
  '#b45309',
  '#be123c',
  '#64748b',
  '#4f46e5',
];

function CategoryTooltip({ active, payload }) {
  if (!active || !payload?.length) {
    return null;
  }

  const item = payload[0].payload;
  return (
    <div className="bg-white border border-slate-200 rounded-md px-3 py-2 text-xs space-y-0.5">
      <p className="font-semibold text-slate-900">{item.category}</p>
      <p className="text-slate-700 tabular-nums">
        {formatCurrency(item.totalAmount)} ({item.percentage}%)
      </p>
      <p className="text-slate-500">
        {item.transactionCount} {item.transactionCount === 1 ? 'transaction' : 'transactions'}
      </p>
    </div>
  );
}

export default function CategoryPieChart({
  data,
  categoryType,
  onCategoryTypeChange,
  isLoading,
  error,
  onRetry,
}) {
  const totalSum = (data || []).reduce((sum, item) => sum + Number(item.totalAmount ?? 0), 0);

  const chartData = (data || []).map((item) => {
    const amount = Number(item.totalAmount ?? 0);
    const percentage = totalSum > 0 ? ((amount / totalSum) * 100).toFixed(1) : '0.0';
    return {
      category: item.category,
      totalAmount: amount,
      transactionCount: item.transactionCount ?? 0,
      percentage,
    };
  });

  return (
    <section className="bg-white border border-slate-200 rounded-lg p-5 flex flex-col">
      <div className="flex flex-wrap items-center justify-between gap-2 mb-4">
        <div>
          <h2 className="text-base font-semibold text-slate-900">Category Breakdown</h2>
          <p className="text-xs text-slate-500">
            {categoryType === 'INCOME' ? 'Income' : 'Expense'} distribution by category
          </p>
        </div>

        <div className="inline-flex rounded-md border border-slate-300 bg-slate-50 p-0.5" role="group" aria-label="Category type toggle">
          <button
            type="button"
            aria-pressed={categoryType === 'EXPENSE'}
            onClick={() => onCategoryTypeChange('EXPENSE')}
            className={`px-2.5 py-1 rounded text-xs font-medium cursor-pointer ${
              categoryType === 'EXPENSE'
                ? 'bg-white text-slate-900 border border-slate-200'
                : 'text-slate-600 hover:text-slate-900'
            }`}
          >
            Expenses
          </button>
          <button
            type="button"
            aria-pressed={categoryType === 'INCOME'}
            onClick={() => onCategoryTypeChange('INCOME')}
            className={`px-2.5 py-1 rounded text-xs font-medium cursor-pointer ${
              categoryType === 'INCOME'
                ? 'bg-white text-slate-900 border border-slate-200'
                : 'text-slate-600 hover:text-slate-900'
            }`}
          >
            Income
          </button>
        </div>
      </div>

      {error ? (
        <div className="space-y-3 py-6">
          <AlertMessage type="error" message={error} />
          <button
            type="button"
            onClick={onRetry}
            className="rounded-md border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 cursor-pointer"
          >
            Retry
          </button>
        </div>
      ) : isLoading ? (
        <div role="status" className="h-72 flex items-center justify-center text-sm text-slate-500">
          Loading category breakdown...
        </div>
      ) : chartData.length === 0 ? (
        <div className="h-72 border border-dashed border-slate-200 rounded-md flex items-center justify-center px-4 text-center text-sm text-slate-500">
          No {categoryType === 'INCOME' ? 'income' : 'expense'} categories recorded for the selected period.
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 items-center">
          <div className="h-60 w-full min-w-0">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie
                  data={chartData}
                  dataKey="totalAmount"
                  nameKey="category"
                  cx="50%"
                  cy="50%"
                  innerRadius={48}
                  outerRadius={82}
                  paddingAngle={2}
                >
                  {chartData.map((entry, idx) => (
                    <Cell
                      key={entry.category}
                      fill={CHART_COLORS[idx % CHART_COLORS.length]}
                    />
                  ))}
                </Pie>
                <Tooltip content={<CategoryTooltip />} />
              </PieChart>
            </ResponsiveContainer>
          </div>

          <ul className="space-y-2 max-h-60 overflow-y-auto pr-1" aria-label="Category totals list">
            {chartData.map((item, idx) => (
              <li
                key={item.category}
                className="flex items-start justify-between gap-2 text-xs border-b border-slate-100 pb-1.5 last:border-b-0"
              >
                <div className="flex items-start gap-2 min-w-0">
                  <span
                    className="w-2.5 h-2.5 rounded-sm mt-0.5 shrink-0"
                    style={{ backgroundColor: CHART_COLORS[idx % CHART_COLORS.length] }}
                    aria-hidden="true"
                  />
                  <div className="min-w-0">
                    <p className="font-medium text-slate-900 break-words">{item.category}</p>
                    <p className="text-slate-500">
                      {item.percentage}% · {item.transactionCount} tx
                    </p>
                  </div>
                </div>
                <span className="font-semibold text-slate-900 tabular-nums shrink-0">
                  {formatCurrency(item.totalAmount)}
                </span>
              </li>
            ))}
          </ul>
        </div>
      )}
    </section>
  );
}
