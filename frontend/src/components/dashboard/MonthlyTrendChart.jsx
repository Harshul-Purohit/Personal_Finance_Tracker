import {
  Bar,
  BarChart,
  CartesianGrid,
  Legend,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { formatCurrency, formatYearMonth } from '../../utils/formatters';
import AlertMessage from '../common/AlertMessage';

function MonthlyTooltip({ active, payload, label }) {
  if (!active || !payload?.length) {
    return null;
  }

  return (
    <div className="bg-white border border-slate-200 rounded-md px-3 py-2 text-xs space-y-1">
      <p className="font-semibold text-slate-900">{label}</p>
      {payload.map((entry) => (
        <p key={entry.dataKey} className="flex items-center justify-between gap-4 text-slate-700">
          <span>{entry.name}:</span>
          <span className="font-medium tabular-nums">{formatCurrency(entry.value)}</span>
        </p>
      ))}
    </div>
  );
}

export default function MonthlyTrendChart({ data, isLoading, error, onRetry }) {
  const chartData = (data || []).map((item) => ({
    month: item.month,
    label: formatYearMonth(item.month),
    income: Number(item.totalIncome ?? 0),
    expense: Number(item.totalExpense ?? 0),
  }));

  return (
    <section className="bg-white border border-slate-200 rounded-lg p-5 flex flex-col">
      <div className="mb-4">
        <h2 className="text-base font-semibold text-slate-900">Monthly Income vs. Expenses</h2>
        <p className="text-xs text-slate-500">Chronological monthly comparison in INR</p>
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
          Loading monthly trends...
        </div>
      ) : chartData.length === 0 ? (
        <div className="h-72 border border-dashed border-slate-200 rounded-md flex items-center justify-center px-4 text-center text-sm text-slate-500">
          No monthly transaction data available for the selected period.
        </div>
      ) : (
        <div className="h-72 w-full min-w-0">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={chartData} margin={{ top: 8, right: 12, left: 4, bottom: 4 }}>
              <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" vertical={false} />
              <XAxis
                dataKey="label"
                tick={{ fontSize: 12, fill: '#475569' }}
                axisLine={{ stroke: '#cbd5e1' }}
                tickLine={false}
              />
              <YAxis
                tick={{ fontSize: 12, fill: '#475569' }}
                axisLine={false}
                tickLine={false}
                width={68}
                tickFormatter={(value) => `₹${Number(value).toLocaleString('en-IN')}`}
              />
              <Tooltip content={<MonthlyTooltip />} />
              <Legend wrapperStyle={{ fontSize: '12px' }} />
              <Bar dataKey="income" name="Income" fill="#047857" radius={[3, 3, 0, 0]} />
              <Bar dataKey="expense" name="Expenses" fill="#dc2626" radius={[3, 3, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </div>
      )}
    </section>
  );
}
