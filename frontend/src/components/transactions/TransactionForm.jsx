import { useEffect, useState } from 'react';
import { parseApiError } from '../../utils/errorParser';
import { validateTransactionForm } from '../../utils/validation';
import AlertMessage from '../common/AlertMessage';
import FormField from '../common/FormField';

const SUGGESTED_CATEGORIES = [
  'Salary',
  'Freelance',
  'Investment',
  'Food',
  'Groceries',
  'Rent',
  'Utilities',
  'Transport',
  'Healthcare',
  'Entertainment',
  'Shopping',
  'Other',
];

function getTodayLocalDate() {
  const now = new Date();
  const year = now.getFullYear();
  const month = String(now.getMonth() + 1).padStart(2, '0');
  const day = String(now.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
}

function buildInitialState(initialData) {
  if (initialData) {
    return {
      type: initialData.type || 'EXPENSE',
      amount: initialData.amount !== undefined && initialData.amount !== null ? String(initialData.amount) : '',
      category: initialData.category || '',
      date: initialData.date || getTodayLocalDate(),
      note: initialData.note || '',
    };
  }
  return {
    type: 'EXPENSE',
    amount: '',
    category: '',
    date: getTodayLocalDate(),
    note: '',
  };
}

export default function TransactionForm({ initialData = null, onSubmit, onCancel }) {
  const isEditMode = Boolean(initialData?.id);
  const [formData, setFormData] = useState(() => buildInitialState(initialData));
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitError, setSubmitError] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    setFormData(buildInitialState(initialData));
    setFieldErrors({});
    setSubmitError('');
  }, [initialData]);

  const handleChange = (event) => {
    const { name, value } = event.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
    if (fieldErrors[name]) {
      setFieldErrors((prev) => ({ ...prev, [name]: '' }));
    }
    if (submitError) {
      setSubmitError('');
    }
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (isSubmitting) {
      return;
    }

    const validation = validateTransactionForm(formData);
    if (!validation.isValid) {
      setFieldErrors(validation.errors);
      setSubmitError('');
      return;
    }

    setIsSubmitting(true);
    setFieldErrors({});
    setSubmitError('');

    try {
      await onSubmit(formData);
    } catch (error) {
      const parsed = parseApiError(error);
      setFieldErrors(parsed.fieldErrors);
      setSubmitError(parsed.message);
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} noValidate className="space-y-4">
      <AlertMessage type="error" message={submitError} />

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
        <div>
          <label htmlFor="tx-type" className="block text-sm font-medium text-slate-700 mb-1">
            Type
          </label>
          <select
            id="tx-type"
            name="type"
            value={formData.type}
            onChange={handleChange}
            disabled={isSubmitting}
            aria-invalid={Boolean(fieldErrors.type)}
            aria-describedby={fieldErrors.type ? 'tx-type-error' : undefined}
            className="w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm text-slate-900 focus:border-slate-900 focus:outline-none focus:ring-2 focus:ring-slate-900/15 disabled:bg-slate-100"
          >
            <option value="EXPENSE">Expense</option>
            <option value="INCOME">Income</option>
          </select>
          {fieldErrors.type && (
            <p id="tx-type-error" className="mt-1 text-xs text-red-600">{fieldErrors.type}</p>
          )}
        </div>

        <FormField
          id="tx-amount"
          name="amount"
          type="number"
          label="Amount (INR)"
          placeholder="0.00"
          min="0.01"
          step="0.01"
          value={formData.amount}
          onChange={handleChange}
          error={fieldErrors.amount}
          disabled={isSubmitting}
        />
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
        <div>
          <label htmlFor="tx-category" className="block text-sm font-medium text-slate-700 mb-1">
            Category
          </label>
          <input
            id="tx-category"
            name="category"
            type="text"
            list="transaction-category-options"
            value={formData.category}
            onChange={handleChange}
            placeholder="e.g., Food, Salary, Rent"
            disabled={isSubmitting}
            aria-invalid={Boolean(fieldErrors.category)}
            aria-describedby={fieldErrors.category ? 'tx-category-error' : undefined}
            className={`w-full rounded-md border px-3 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-slate-900/15 disabled:bg-slate-100 ${
              fieldErrors.category
                ? 'border-red-400 focus:border-red-500'
                : 'border-slate-300 focus:border-slate-900'
            }`}
          />
          <datalist id="transaction-category-options">
            {SUGGESTED_CATEGORIES.map((cat) => (
              <option key={cat} value={cat} />
            ))}
          </datalist>
          {fieldErrors.category && (
            <p id="tx-category-error" className="mt-1 text-xs text-red-600">
              {fieldErrors.category}
            </p>
          )}
        </div>

        <FormField
          id="tx-date"
          name="date"
          type="date"
          label="Date"
          value={formData.date}
          onChange={handleChange}
          error={fieldErrors.date}
          disabled={isSubmitting}
        />
      </div>

      <div>
        <div className="flex items-center justify-between mb-1">
          <label htmlFor="tx-note" className="block text-sm font-medium text-slate-700">
            Note <span className="text-slate-400 font-normal">(optional)</span>
          </label>
          <span className="text-xs text-slate-400">{formData.note.length}/250</span>
        </div>
        <textarea
          id="tx-note"
          name="note"
          rows={3}
          value={formData.note}
          onChange={handleChange}
          placeholder="Add an optional description"
          disabled={isSubmitting}
          aria-invalid={Boolean(fieldErrors.note)}
          aria-describedby={fieldErrors.note ? 'tx-note-error' : undefined}
          className={`w-full rounded-md border px-3 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-slate-900/15 disabled:bg-slate-100 ${
            fieldErrors.note
              ? 'border-red-400 focus:border-red-500'
              : 'border-slate-300 focus:border-slate-900'
          }`}
        />
        {fieldErrors.note && (
          <p id="tx-note-error" className="mt-1 text-xs text-red-600">
            {fieldErrors.note}
          </p>
        )}
      </div>

      <div className="flex items-center justify-end gap-2 pt-2 border-t border-slate-200">
        <button
          type="button"
          onClick={onCancel}
          disabled={isSubmitting}
          className="rounded-md border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-60 cursor-pointer"
        >
          Cancel
        </button>
        <button
          type="submit"
          disabled={isSubmitting}
          className="rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 disabled:opacity-60 disabled:cursor-not-allowed cursor-pointer"
        >
          {isSubmitting
            ? isEditMode
              ? 'Saving...'
              : 'Adding...'
            : isEditMode
              ? 'Save changes'
              : 'Add transaction'}
        </button>
      </div>
    </form>
  );
}
