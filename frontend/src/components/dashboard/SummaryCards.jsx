import { formatCurrency } from '../../utils/formatters';
import AlertMessage from '../common/AlertMessage';

export default function SummaryCards({ summary, isLoading, error, onRetry }) {
  if (error) {
    return (
      <div className="bg-white border border-slate-200 rounded-lg p-5 space-y-3">
        <AlertMessage type="error" message={error} />
        <button
          type="button"
          onClick={onRetry}
          className="rounded-md border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 cursor-pointer"
        >
          Retry
        </button>
      </div>
    );
  }

  if (isLoading) {
    return (
      <section aria-label="Loading financial summary" className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {[0, 1, 2, 3].map((idx) => (
          <div key={idx} className="bg-white border border-slate-200 rounded-lg p-4 space-y-2.5">
            <div className="h-3 w-24 bg-slate-200 rounded" />
            <div className="h-7 w-32 bg-slate-100 rounded" />
          </div>
        ))}
      </section>
    );
  }

  const totalIncome = summary?.totalIncome ?? 0;
  const totalExpense = summary?.totalExpense ?? 0;
  const balance = summary?.balance ?? 0;
  const totalTransactions = summary?.totalTransactions ?? 0;
  const isNegativeBalance = Number(balance) < 0;

  const cards = [
    {
      label: 'Total Balance',
      value: formatCurrency(balance),
      valueClass: isNegativeBalance ? 'text-red-700' : 'text-slate-900',
    },
    {
      label: 'Total Income',
      value: formatCurrency(totalIncome),
      valueClass: 'text-emerald-700',
    },
    {
      label: 'Total Expenses',
      value: formatCurrency(totalExpense),
      valueClass: 'text-red-700',
    },
    {
      label: 'Total Transactions',
      value: String(totalTransactions),
      valueClass: 'text-slate-900',
    },
  ];

  return (
    <section aria-label="Financial summary" className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
      {cards.map((card) => (
        <div key={card.label} className="bg-white border border-slate-200 rounded-lg p-4">
          <p className="text-xs font-medium uppercase tracking-wide text-slate-500">
            {card.label}
          </p>
          <p className={`mt-2 text-2xl font-semibold tabular-nums break-words ${card.valueClass}`}>
            {card.value}
          </p>
        </div>
      ))}
    </section>
  );
}
