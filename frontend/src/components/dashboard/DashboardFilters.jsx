import { useEffect, useState } from 'react';
import { DEFAULT_DASHBOARD_FILTERS } from '../../hooks/useDashboard';
import { formatDate } from '../../utils/formatters';
import { validateFilterDates } from '../../utils/validation';
import AlertMessage from '../common/AlertMessage';

function describePeriod(filters) {
  if (filters.mode === 'YEAR' && filters.year) {
    return `Year ${filters.year}`;
  }
  if (filters.mode === 'RANGE') {
    if (filters.startDate && filters.endDate) {
      return `${formatDate(filters.startDate)} – ${formatDate(filters.endDate)}`;
    }
    if (filters.startDate) {
      return `From ${formatDate(filters.startDate)}`;
    }
    if (filters.endDate) {
      return `Up to ${formatDate(filters.endDate)}`;
    }
  }
  return 'All Time';
}

export default function DashboardFilters({ filters, isLoading, onApply, onClear }) {
  const [draft, setDraft] = useState(filters);
  const [error, setError] = useState('');

  useEffect(() => {
    setDraft(filters);
    setError('');
  }, [filters]);

  const handleModeChange = (event) => {
    const nextMode = event.target.value;
    setError('');
    if (nextMode === 'ALL') {
      const next = { ...DEFAULT_DASHBOARD_FILTERS, mode: 'ALL' };
      setDraft(next);
      onClear();
      return;
    }
    setDraft((prev) => ({ ...prev, mode: nextMode }));
  };

  const handleFieldChange = (event) => {
    const { name, value } = event.target;
    setDraft((prev) => ({ ...prev, [name]: value }));
    if (error) {
      setError('');
    }
  };

  const handleSubmit = (event) => {
    event.preventDefault();

    if (draft.mode === 'YEAR') {
      const numericYear = Number(draft.year);
      if (!draft.year || Number.isNaN(numericYear) || numericYear < 1900 || numericYear > 9999) {
        setError('Please enter a valid 4-digit year between 1900 and 9999.');
        return;
      }
    }

    if (draft.mode === 'RANGE') {
      if (!draft.startDate && !draft.endDate) {
        setError('Select at least a start date or an end date.');
        return;
      }
      const dateError = validateFilterDates({
        startDate: draft.startDate,
        endDate: draft.endDate,
      });
      if (dateError) {
        setError(dateError);
        return;
      }
    }

    setError('');
    onApply(draft);
  };

  const handleClear = () => {
    setDraft(DEFAULT_DASHBOARD_FILTERS);
    setError('');
    onClear();
  };

  const isFiltered = filters.mode !== 'ALL';

  return (
    <form
      onSubmit={handleSubmit}
      aria-label="Dashboard period filters"
      className="bg-white border border-slate-200 rounded-lg p-4 space-y-3"
    >
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2">
        <div className="text-xs text-slate-600">
          Period: <span className="font-semibold text-slate-900">{describePeriod(filters)}</span>
        </div>

        <div className="flex flex-wrap items-end gap-2">
          <div>
            <label htmlFor="dashboard-period-mode" className="block text-xs font-medium text-slate-600 mb-1">
              Filter period
            </label>
            <select
              id="dashboard-period-mode"
              name="mode"
              value={draft.mode}
              onChange={handleModeChange}
              disabled={isLoading}
              className="rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-sm text-slate-900 focus:border-slate-900 focus:outline-none"
            >
              <option value="ALL">All Time</option>
              <option value="YEAR">By Year</option>
              <option value="RANGE">Custom Range</option>
            </select>
          </div>

          {draft.mode === 'YEAR' && (
            <div>
              <label htmlFor="dashboard-year" className="block text-xs font-medium text-slate-600 mb-1">
                Year
              </label>
              <input
                id="dashboard-year"
                name="year"
                type="number"
                min="1900"
                max="9999"
                value={draft.year}
                onChange={handleFieldChange}
                disabled={isLoading}
                className="w-28 rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-sm text-slate-900 focus:border-slate-900 focus:outline-none"
              />
            </div>
          )}

          {draft.mode === 'RANGE' && (
            <>
              <div>
                <label htmlFor="dashboard-start-date" className="block text-xs font-medium text-slate-600 mb-1">
                  Start date
                </label>
                <input
                  id="dashboard-start-date"
                  name="startDate"
                  type="date"
                  value={draft.startDate}
                  onChange={handleFieldChange}
                  disabled={isLoading}
                  className="rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-sm text-slate-900 focus:border-slate-900 focus:outline-none"
                />
              </div>
              <div>
                <label htmlFor="dashboard-end-date" className="block text-xs font-medium text-slate-600 mb-1">
                  End date
                </label>
                <input
                  id="dashboard-end-date"
                  name="endDate"
                  type="date"
                  value={draft.endDate}
                  onChange={handleFieldChange}
                  disabled={isLoading}
                  className="rounded-md border border-slate-300 bg-white px-2.5 py-1.5 text-sm text-slate-900 focus:border-slate-900 focus:outline-none"
                />
              </div>
            </>
          )}

          {draft.mode !== 'ALL' && (
            <button
              type="submit"
              disabled={isLoading}
              className="rounded-md bg-slate-900 px-3.5 py-1.5 text-xs font-medium text-white hover:bg-slate-800 disabled:opacity-60 cursor-pointer"
            >
              Apply
            </button>
          )}

          {isFiltered && (
            <button
              type="button"
              onClick={handleClear}
              disabled={isLoading}
              className="rounded-md border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-60 cursor-pointer"
            >
              Clear Filters
            </button>
          )}
        </div>
      </div>

      <AlertMessage type="error" message={error} />
    </form>
  );
}
