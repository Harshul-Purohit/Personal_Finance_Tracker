import { Pencil, Trash2 } from 'lucide-react';
import { formatCurrency, formatDate } from '../../utils/formatters';

function TypeBadge({ type }) {
  const isIncome = type === 'INCOME';
  return (
    <span
      className={`inline-block rounded border px-2 py-0.5 text-xs font-medium ${
        isIncome
          ? 'border-emerald-200 bg-emerald-50 text-emerald-700'
          : 'border-red-200 bg-red-50 text-red-700'
      }`}
    >
      {isIncome ? 'Income' : 'Expense'}
    </span>
  );
}

export default function TransactionItem({ transaction, variant = 'row', onEdit, onDelete }) {
  const isIncome = transaction.type === 'INCOME';
  const formattedAmount = formatCurrency(transaction.amount);
  const formattedDate = formatDate(transaction.date);

  if (variant === 'card') {
    return (
      <article className="bg-white border border-slate-200 rounded-lg p-4 space-y-2.5">
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0">
            <div className="flex items-center gap-2 flex-wrap">
              <TypeBadge type={transaction.type} />
              <span className="text-xs text-slate-500">{formattedDate}</span>
            </div>
            <h3 className="mt-1.5 text-sm font-semibold text-slate-900 break-words">
              {transaction.category}
            </h3>
          </div>
          <p
            className={`text-sm font-semibold shrink-0 ${
              isIncome ? 'text-emerald-700' : 'text-slate-900'
            }`}
          >
            {isIncome ? `+${formattedAmount}` : `-${formattedAmount}`}
          </p>
        </div>

        {transaction.note && (
          <p className="text-xs text-slate-600 break-words">{transaction.note}</p>
        )}

        <div className="flex items-center justify-end gap-2 pt-2 border-t border-slate-100">
          <button
            type="button"
            onClick={() => onEdit(transaction)}
            aria-label={`Edit ${transaction.category} transaction`}
            className="inline-flex items-center gap-1 rounded border border-slate-300 bg-white px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50 cursor-pointer"
          >
            <Pencil className="w-3.5 h-3.5" />
            Edit
          </button>
          <button
            type="button"
            onClick={() => onDelete(transaction)}
            aria-label={`Delete ${transaction.category} transaction`}
            className="inline-flex items-center gap-1 rounded border border-red-200 bg-white px-2.5 py-1 text-xs font-medium text-red-700 hover:bg-red-50 cursor-pointer"
          >
            <Trash2 className="w-3.5 h-3.5" />
            Delete
          </button>
        </div>
      </article>
    );
  }

  return (
    <tr className="border-b border-slate-200 last:border-b-0 hover:bg-slate-50/70">
      <td className="px-4 py-3 whitespace-nowrap">
        <TypeBadge type={transaction.type} />
      </td>
      <td className="px-4 py-3 text-sm font-medium text-slate-900 max-w-[180px] break-words">
        {transaction.category}
      </td>
      <td
        className={`px-4 py-3 text-sm font-semibold whitespace-nowrap ${
          isIncome ? 'text-emerald-700' : 'text-slate-900'
        }`}
      >
        {isIncome ? `+${formattedAmount}` : `-${formattedAmount}`}
      </td>
      <td className="px-4 py-3 text-sm text-slate-600 whitespace-nowrap">{formattedDate}</td>
      <td className="px-4 py-3 text-sm text-slate-600 max-w-xs break-words">
        {transaction.note || '—'}
      </td>
      <td className="px-4 py-3 whitespace-nowrap text-right">
        <div className="inline-flex items-center gap-2">
          <button
            type="button"
            onClick={() => onEdit(transaction)}
            aria-label={`Edit ${transaction.category} transaction`}
            className="inline-flex items-center gap-1 rounded border border-slate-300 bg-white px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50 cursor-pointer"
          >
            <Pencil className="w-3.5 h-3.5" />
            Edit
          </button>
          <button
            type="button"
            onClick={() => onDelete(transaction)}
            aria-label={`Delete ${transaction.category} transaction`}
            className="inline-flex items-center gap-1 rounded border border-red-200 bg-white px-2.5 py-1 text-xs font-medium text-red-700 hover:bg-red-50 cursor-pointer"
          >
            <Trash2 className="w-3.5 h-3.5" />
            Delete
          </button>
        </div>
      </td>
    </tr>
  );
}
