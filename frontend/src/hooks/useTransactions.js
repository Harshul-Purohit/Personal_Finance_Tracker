import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  createTransaction,
  deleteTransaction,
  getTransactions,
  updateTransaction,
} from '../services/transactionService';
import { parseApiError } from '../utils/errorParser';

export const DEFAULT_TRANSACTION_FILTERS = {
  type: '',
  category: '',
  startDate: '',
  endDate: '',
  sortBy: 'date',
  sortDir: 'desc',
};

export function useTransactions() {
  const [transactions, setTransactions] = useState([]);
  const [filters, setFilters] = useState(DEFAULT_TRANSACTION_FILTERS);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState('');
  const [reloadTick, setReloadTick] = useState(0);

  const hasActiveFilters = useMemo(
    () =>
      Boolean(
        filters.type ||
          filters.category.trim() ||
          filters.startDate ||
          filters.endDate ||
          filters.sortBy !== DEFAULT_TRANSACTION_FILTERS.sortBy ||
          filters.sortDir !== DEFAULT_TRANSACTION_FILTERS.sortDir
      ),
    [filters]
  );

  useEffect(() => {
    let isMounted = true;

    async function loadTransactions() {
      setIsLoading(true);
      setError('');
      try {
        const data = await getTransactions(filters);
        if (isMounted) {
          setTransactions(Array.isArray(data) ? data : []);
        }
      } catch (err) {
        if (isMounted) {
          const parsed = parseApiError(err);
          setError(parsed.message);
        }
      } finally {
        if (isMounted) {
          setIsLoading(false);
        }
      }
    }

    loadTransactions();

    return () => {
      isMounted = false;
    };
  }, [filters, reloadTick]);

  const refetch = useCallback(() => {
    setReloadTick((prev) => prev + 1);
  }, []);

  const addTransaction = useCallback(
    async (payload) => {
      const created = await createTransaction(payload);
      setReloadTick((prev) => prev + 1);
      return created;
    },
    []
  );

  const editTransaction = useCallback(
    async (id, payload) => {
      const updated = await updateTransaction(id, payload);
      setReloadTick((prev) => prev + 1);
      return updated;
    },
    []
  );

  const removeTransaction = useCallback(async (id) => {
    await deleteTransaction(id);
    setTransactions((prev) => prev.filter((item) => item.id !== id));
  }, []);

  const applyFilters = useCallback((nextFilters) => {
    setFilters((prev) => {
      const updated = { ...prev, ...nextFilters };
      const unchanged =
        updated.type === prev.type &&
        updated.category === prev.category &&
        updated.startDate === prev.startDate &&
        updated.endDate === prev.endDate &&
        updated.sortBy === prev.sortBy &&
        updated.sortDir === prev.sortDir;
      return unchanged ? prev : updated;
    });
  }, []);

  const clearFilters = useCallback(() => {
    setFilters(DEFAULT_TRANSACTION_FILTERS);
  }, []);

  return {
    transactions,
    filters,
    isLoading,
    error,
    hasActiveFilters,
    refetch,
    addTransaction,
    editTransaction,
    removeTransaction,
    applyFilters,
    clearFilters,
  };
}
