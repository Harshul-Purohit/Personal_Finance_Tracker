import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  createBudget,
  deleteBudget,
  getBudgetStatus,
  updateBudget,
} from '../services/budgetService';
import { parseApiError } from '../utils/errorParser';

export function getDefaultBudgetPeriod() {
  const now = new Date();
  return {
    month: now.getMonth() + 1,
    year: now.getFullYear(),
  };
}

export function useBudgets(initialPeriod = null) {
  const [period, setPeriod] = useState(() => initialPeriod || getDefaultBudgetPeriod());
  const [budgetStatuses, setBudgetStatuses] = useState([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState('');
  const [reloadTick, setReloadTick] = useState(0);

  const requestIdRef = useRef(0);

  useEffect(() => {
    let isMounted = true;
    const reqId = ++requestIdRef.current;

    async function loadBudgetStatus() {
      setIsLoading(true);
      setError('');

      try {
        const data = await getBudgetStatus({
          month: period.month,
          year: period.year,
        });
        if (!isMounted || requestIdRef.current !== reqId) {
          return;
        }
        setBudgetStatuses(Array.isArray(data) ? data : []);
      } catch (err) {
        if (!isMounted || requestIdRef.current !== reqId) {
          return;
        }
        const parsed = parseApiError(err);
        setError(parsed.message);
      } finally {
        if (isMounted && requestIdRef.current === reqId) {
          setIsLoading(false);
        }
      }
    }

    loadBudgetStatus();

    return () => {
      isMounted = false;
    };
  }, [period.month, period.year, reloadTick]);

  const overview = useMemo(() => {
    let totalAllocated = 0;
    let totalSpent = 0;

    for (const item of budgetStatuses) {
      totalAllocated += Number(item.monthlyLimit ?? 0);
      totalSpent += Number(item.spentAmount ?? 0);
    }

    return {
      totalBudgets: budgetStatuses.length,
      totalAllocated,
      totalSpent,
      totalRemaining: totalAllocated - totalSpent,
    };
  }, [budgetStatuses]);

  const refetch = useCallback(() => {
    setReloadTick((prev) => prev + 1);
  }, []);

  const changePeriod = useCallback((nextPeriod) => {
    const nextMonth = Number(nextPeriod.month);
    const nextYear = Number(nextPeriod.year);
    setPeriod((prev) => {
      if (prev.month === nextMonth && prev.year === nextYear) {
        return prev;
      }
      return { month: nextMonth, year: nextYear };
    });
  }, []);

  const resetPeriod = useCallback(() => {
    const current = getDefaultBudgetPeriod();
    setPeriod((prev) => {
      if (prev.month === current.month && prev.year === current.year) {
        return prev;
      }
      return current;
    });
  }, []);

  const addBudget = useCallback(async (payload) => {
    const created = await createBudget(payload);
    setReloadTick((prev) => prev + 1);
    return created;
  }, []);

  const editBudget = useCallback(async (id, payload) => {
    const updated = await updateBudget(id, payload);
    setReloadTick((prev) => prev + 1);
    return updated;
  }, []);

  const removeBudget = useCallback(async (id) => {
    await deleteBudget(id);
    setBudgetStatuses((prev) => prev.filter((item) => item.budgetId !== id));
    setReloadTick((prev) => prev + 1);
  }, []);

  return {
    period,
    budgetStatuses,
    overview,
    isLoading,
    error,
    refetch,
    changePeriod,
    resetPeriod,
    addBudget,
    editBudget,
    removeBudget,
  };
}
