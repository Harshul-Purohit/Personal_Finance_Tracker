import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  getCategorySummary,
  getDashboardSummary,
  getMonthlySummary,
} from '../services/dashboardService';
import { parseApiError } from '../utils/errorParser';

export const DEFAULT_DASHBOARD_FILTERS = {
  mode: 'ALL', // 'ALL' | 'YEAR' | 'RANGE'
  year: String(new Date().getFullYear()),
  startDate: '',
  endDate: '',
};

function resolvePeriodParams(filters) {
  if (filters.mode === 'YEAR' && filters.year) {
    return {
      year: Number(filters.year),
      startDate: `${filters.year}-01-01`,
      endDate: `${filters.year}-12-31`,
    };
  }
  if (filters.mode === 'RANGE') {
    return {
      year: null,
      startDate: filters.startDate || '',
      endDate: filters.endDate || '',
    };
  }
  return { year: null, startDate: '', endDate: '' };
}

export function useDashboard() {
  const [filters, setFilters] = useState(DEFAULT_DASHBOARD_FILTERS);
  const [categoryType, setCategoryType] = useState('EXPENSE');

  const [summary, setSummary] = useState(null);
  const [summaryLoading, setSummaryLoading] = useState(true);
  const [summaryError, setSummaryError] = useState('');

  const [monthly, setMonthly] = useState([]);
  const [monthlyLoading, setMonthlyLoading] = useState(true);
  const [monthlyError, setMonthlyError] = useState('');

  const [categories, setCategories] = useState([]);
  const [categoriesLoading, setCategoriesLoading] = useState(true);
  const [categoriesError, setCategoriesError] = useState('');

  const [reloadTick, setReloadTick] = useState(0);
  const overviewReqId = useRef(0);
  const categoryReqId = useRef(0);

  const periodParams = useMemo(() => resolvePeriodParams(filters), [filters]);

  // Fetch summary + monthly trends when the selected date period changes
  useEffect(() => {
    const requestId = ++overviewReqId.current;
    let isMounted = true;

    async function loadOverview() {
      setSummaryLoading(true);
      setMonthlyLoading(true);
      setSummaryError('');
      setMonthlyError('');

      const [summaryResult, monthlyResult] = await Promise.allSettled([
        getDashboardSummary({
          startDate: periodParams.startDate,
          endDate: periodParams.endDate,
        }),
        getMonthlySummary({
          year: periodParams.year,
          startDate: periodParams.year ? '' : periodParams.startDate,
          endDate: periodParams.year ? '' : periodParams.endDate,
        }),
      ]);

      if (!isMounted || requestId !== overviewReqId.current) {
        return;
      }

      if (summaryResult.status === 'fulfilled') {
        setSummary(summaryResult.value);
      } else {
        setSummaryError(parseApiError(summaryResult.reason).message);
      }
      setSummaryLoading(false);

      if (monthlyResult.status === 'fulfilled') {
        setMonthly(Array.isArray(monthlyResult.value) ? monthlyResult.value : []);
      } else {
        setMonthlyError(parseApiError(monthlyResult.reason).message);
      }
      setMonthlyLoading(false);
    }

    loadOverview();

    return () => {
      isMounted = false;
    };
  }, [periodParams, reloadTick]);

  // Fetch category analytics independently when period or categoryType (EXPENSE/INCOME) changes
  useEffect(() => {
    const requestId = ++categoryReqId.current;
    let isMounted = true;

    async function loadCategories() {
      setCategoriesLoading(true);
      setCategoriesError('');

      try {
        const data = await getCategorySummary({
          type: categoryType,
          startDate: periodParams.startDate,
          endDate: periodParams.endDate,
        });
        if (isMounted && requestId === categoryReqId.current) {
          setCategories(Array.isArray(data) ? data : []);
        }
      } catch (err) {
        if (isMounted && requestId === categoryReqId.current) {
          setCategoriesError(parseApiError(err).message);
        }
      } finally {
        if (isMounted && requestId === categoryReqId.current) {
          setCategoriesLoading(false);
        }
      }
    }

    loadCategories();

    return () => {
      isMounted = false;
    };
  }, [categoryType, periodParams, reloadTick]);

  const applyFilters = useCallback((nextFilters) => {
    setFilters((prev) => {
      const updated = { ...prev, ...nextFilters };
      const unchanged =
        updated.mode === prev.mode &&
        updated.year === prev.year &&
        updated.startDate === prev.startDate &&
        updated.endDate === prev.endDate;
      return unchanged ? prev : updated;
    });
  }, []);

  const clearFilters = useCallback(() => {
    setFilters(DEFAULT_DASHBOARD_FILTERS);
  }, []);

  const retryAll = useCallback(() => {
    setReloadTick((prev) => prev + 1);
  }, []);

  return {
    filters,
    periodParams,
    categoryType,
    setCategoryType,
    summary,
    summaryLoading,
    summaryError,
    monthly,
    monthlyLoading,
    monthlyError,
    categories,
    categoriesLoading,
    categoriesError,
    applyFilters,
    clearFilters,
    retryAll,
  };
}
