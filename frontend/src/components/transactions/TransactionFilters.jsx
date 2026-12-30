import { useEffect, useState } from 'react';
import { DEFAULT_TRANSACTION_FILTERS } from '../../hooks/useTransactions';
import { validateFilterDates } from '../../utils/validation';
import AlertMessage from '../common/AlertMessage';

export default function TransactionFilters({
  filters,
  hasActiveFilters,
  isLoading,
  onApply,
  onClear,
}) {
  const [draft, setDraft] = useState(filters);
  const [dateError, setDateError] = useState('');

  useEffect(() => {
    setDraft(filters);
    setDateError('');
  }, [filters]);

  const handleChange = (event) => {
    const { name, value } = event.target;
    setDraft((prev) => ({ ...prev, [name]: value }));
    if (dateError) {
      setDateError('');
    }
  };

  const handleSubmit = (event) => {
    event.preventDefault();
    const validationError = validateFilterDates({
      startDate: draft.startDate,
      endDate: draft.endDate,
    });
    if (validationError) {
      setDateError(validationError);
      return;
    }
    onApply(draft);
  };

  const handleClear = () => {
    setDraft(DEFAULT_TRANSACTION_FILTERS);
    setDateError('');
    onClear();
  };

  return (
    <form
      onSubmit={handleSubmit}
      className="bg-white border border-slate-200 rounded-lg p-4 space-y-3"
      aria-label="Transaction filters"
    >
      <AlertMessage type="error" message={dateError} />

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-6 gap-3">
        <div>
          <label htmlFor="filter-type" className="block text-xs font-medium text-slate-600 mb-1">
            Type
          </label>
          <select
            id="filter-type"
            name="type"
            value={draft.type}
            onChange={handleChange}
            disabled={isLoading}
            className="w-full rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-sm text-slate-900 focus:border-slate-900 focus:outline-none"
          >
            <option value="">All types</option>
            <option value="INCOME">Income</option>
            <option value="EXPENSE">Expense</option>
          </select>
        </div>

        <div>
          <label htmlFor="filter-category" className="block text-xs font-medium text-slate-600 mb-1">
            Category
          </label>
          <input
            id="filter-category"
            name="category"
            type="text"
            value={draft.category}
            onChange={handleChange}
            placeholder="e.g., Food"
            disabled={isLoading}
            className="w-full rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-sm text-slate-900 placeholder:text-slate-400 focus:border-slate-900 focus:outline-none"
          />
        </div>

        <div>
          <label htmlFor="filter-start-date" className="block text-xs font-medium text-slate-600 mb-1">
            Start date
          </label>
          <input
            id="filter-start-date"
            name="startDate"
            type="date"
            value={draft.startDate}
            onChange={handleChange}
            disabled={isLoading}
            className="w-full rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-sm text-slate-900 focus:border-slate-900 focus:outline-none"
          />
        </div>

        <div>
          <label htmlFor="filter-end-date" className="block text-xs font-medium text-slate-600 mb-1">
            End date
          </label>
          <input
            id="filter-end-date"
            name="endDate"
            type="date"
            value={draft.endDate}
            onChange={handleChange}
            disabled={isLoading}
            className="w-full rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-sm text-slate-900 focus:border-slate-900 focus:outline-none"
          />
        </div>

        <div>
          <label htmlFor="filter-sort-by" className="block text-xs font-medium text-slate-600 mb-1">
            Sort by
          </label>
          <select
            id="filter-sort-by"
            name="sortBy"
            value={draft.sortBy}
            onChange={handleChange}
            disabled={isLoading}
            className="w-full rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-sm text-slate-900 focus:border-slate-900 focus:outline-none"
          >
            <option value="date">Date</option>
            <option value="amount">Amount</option>
            <option value="category">Category</option>
            <option value="createdAt">Created time</option>
          </select>
        </div>

        <div>
          <label htmlFor="filter-sort-dir" className="block text-xs font-medium text-slate-600 mb-1">
            Order
          </label>
          <select
            id="filter-sort-dir"
            name="sortDir"
            value={draft.sortDir}
            onChange={handleChange}
            disabled={isLoading}
            className="w-full rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-sm text-slate-900 focus:border-slate-900 focus:outline-none"
          >
            <option value="desc">Newest / High first</option>
            <option value="asc">Oldest / Low first</option>
          </select>
        </div>
      </div>

      <div className="flex flex-wrap items-center justify-end gap-2 pt-1">
        {hasActiveFilters && (
          <button
            type="button"
            onClick={handleClear}
            disabled={isLoading}
            className="rounded-md border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-60 cursor-pointer"
          >
            Clear Filters
          </button>
        )}
        <button
          type="submit"
          disabled={isLoading}
          className="rounded-md bg-slate-900 px-3.5 py-1.5 text-xs font-medium text-white hover:bg-slate-800 disabled:opacity-60 cursor-pointer"
        >
          Apply Filters
        </button>
      </div>
    </form>
  );
}
