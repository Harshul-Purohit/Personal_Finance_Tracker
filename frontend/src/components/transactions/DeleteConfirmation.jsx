import { useState } from 'react';
import { parseApiError } from '../../utils/errorParser';
import { formatCurrency, formatDate } from '../../utils/formatters';
import AlertMessage from '../common/AlertMessage';

export default function DeleteConfirmation({ transaction, onConfirm, onCancel }) {
  const [isDeleting, setIsDeleting] = useState(false);
  const [error, setError] = useState('');

  if (!transaction) {
    return null;
  }

  const handleConfirm = async () => {
    if (isDeleting) {
      return;
    }

    setIsDeleting(true);
    setError('');
    try {
      await onConfirm(transaction.id);
    } catch (err) {
      const parsed = parseApiError(err);
      setError(parsed.message);
      setIsDeleting(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 px-4 py-6"
      role="dialog"
      aria-modal="true"
      aria-labelledby="delete-modal-title"
    >
      <div className="w-full max-w-md rounded-lg border border-slate-200 bg-white p-6 space-y-4">
        <div>
          <h2 id="delete-modal-title" className="text-base font-semibold text-slate-900">
            Delete Transaction
          </h2>
          <p className="mt-1.5 text-sm text-slate-600">
            Are you sure you want to delete this transaction? This action cannot be undone.
          </p>
        </div>

        <div className="rounded-md border border-slate-200 bg-slate-50 px-3.5 py-3 text-sm space-y-1">
          <div className="flex items-center justify-between">
            <span className="font-medium text-slate-900">{transaction.category}</span>
            <span className="font-semibold text-slate-900">
              {formatCurrency(transaction.amount)}
            </span>
          </div>
          <div className="flex items-center justify-between text-xs text-slate-500">
            <span>{transaction.type === 'INCOME' ? 'Income' : 'Expense'}</span>
            <span>{formatDate(transaction.date)}</span>
          </div>
        </div>

        <AlertMessage type="error" message={error} />

        <div className="flex items-center justify-end gap-2 pt-2 border-t border-slate-200">
          <button
            type="button"
            onClick={onCancel}
            disabled={isDeleting}
            className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-60 cursor-pointer"
          >
            Cancel
          </button>
          <button
            type="button"
            onClick={handleConfirm}
            disabled={isDeleting}
            className="rounded-md bg-red-600 px-4 py-2 text-sm font-medium text-white hover:bg-red-700 disabled:opacity-60 disabled:cursor-not-allowed cursor-pointer"
          >
            {isDeleting ? 'Deleting...' : 'Delete'}
          </button>
        </div>
      </div>
    </div>
  );
}
