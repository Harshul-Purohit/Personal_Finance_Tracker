import { useEffect, useState } from 'react';
import { parseApiError } from '../../utils/errorParser';
import { validateBudgetForm } from '../../utils/validation';
import AlertMessage from '../common/AlertMessage';
import FormField from '../common/FormField';

const SUGGESTED_EXPENSE_CATEGORIES = [
  'Food',
  'Groceries',
  'Rent',
  'Utilities',
  'Transport',
  'Healthcare',
  'Entertainment',
  'Shopping',
  'Education',
  'Travel',
  'Other',
];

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

function buildInitialState(initialData, defaultPeriod) {
  if (initialData) {
    return {
      category: initialData.category || '',
      monthlyLimit:
        initialData.monthlyLimit !== undefined && initialData.monthlyLimit !== null
          ? String(initialData.monthlyLimit)
          : '',
      month: String(initialData.month ?? defaultPeriod.month),
      year: String(initialData.year ?? defaultPeriod.year),
    };
  }
  return {
    category: '',
    monthlyLimit: '',
    month: String(defaultPeriod.month),
    year: String(defaultPeriod.year),
  };
}

export default function BudgetForm({
  initialData = null,
  defaultPeriod,
  onSubmit,
  onCancel,
}) {
  const isEditMode = Boolean(initialData?.budgetId || initialData?.id);
  const [formData, setFormData] = useState(() =>
    buildInitialState(initialData, defaultPeriod)
  );
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitError, setSubmitError] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    setFormData(buildInitialState(initialData, defaultPeriod));
    setFieldErrors({});
    setSubmitError('');
  }, [initialData, defaultPeriod]);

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

    const validation = validateBudgetForm(formData);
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

      <div>
        <label
          htmlFor="budget-category"
          className="block text-sm font-medium text-slate-700 mb-1"
        >
          Category
        </label>
        <input
          id="budget-category"
          name="category"
          type="text"
          list="budget-category-options"
          value={formData.category}
          onChange={handleChange}
          placeholder="e.g., Food, Rent, Travel"
          disabled={isSubmitting}
          aria-invalid={Boolean(fieldErrors.category)}
          aria-describedby={fieldErrors.category ? 'budget-category-error' : undefined}
          className={`w-full rounded-md border px-3 py-2 text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none focus:ring-2 focus:ring-slate-900/15 disabled:bg-slate-100 ${
            fieldErrors.category
              ? 'border-red-400 focus:border-red-500'
              : 'border-slate-300 focus:border-slate-900'
          }`}
        />
        <datalist id="budget-category-options">
          {SUGGESTED_EXPENSE_CATEGORIES.map((category) => (
            <option key={category} value={category} />
          ))}
        </datalist>
        {fieldErrors.category && (
          <p id="budget-category-error" className="mt-1 text-xs text-red-600">
            {fieldErrors.category}
          </p>
        )}
      </div>

      <FormField
        id="budget-limit"
        name="monthlyLimit"
        type="number"
        label="Monthly Limit (INR)"
        placeholder="0.00"
        min="0.01"
        step="0.01"
        value={formData.monthlyLimit}
        onChange={handleChange}
        error={fieldErrors.monthlyLimit}
        disabled={isSubmitting}
      />

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
        <div>
          <label
            htmlFor="budget-month"
            className="block text-sm font-medium text-slate-700 mb-1"
          >
            Month
          </label>
          <select
            id="budget-month"
            name="month"
            value={formData.month}
            onChange={handleChange}
            disabled={isSubmitting}
            aria-invalid={Boolean(fieldErrors.month)}
            aria-describedby={fieldErrors.month ? 'budget-month-error' : undefined}
            className={`w-full rounded-md border bg-white px-3 py-2 text-sm text-slate-900 focus:outline-none focus:ring-2 focus:ring-slate-900/15 disabled:bg-slate-100 ${
              fieldErrors.month
                ? 'border-red-400 focus:border-red-500'
                : 'border-slate-300 focus:border-slate-900'
            }`}
          >
            {MONTHS.map((m) => (
              <option key={m.value} value={String(m.value)}>
                {m.label}
              </option>
            ))}
          </select>
          {fieldErrors.month && (
            <p id="budget-month-error" className="mt-1 text-xs text-red-600">{fieldErrors.month}</p>
          )}
        </div>

        <FormField
          id="budget-year"
          name="year"
          type="number"
          label="Year"
          placeholder="2027"
          min={1900}
          max={9999}
          value={formData.year}
          onChange={handleChange}
          error={fieldErrors.year}
          disabled={isSubmitting}
        />
      </div>

      <div className="flex items-center justify-end gap-2 pt-3 border-t border-slate-200">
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
              : 'Creating...'
            : isEditMode
              ? 'Save Changes'
              : 'Save Budget'}
        </button>
      </div>
    </form>
  );
}
