import { useMemo, useState } from 'react';
import { Plus } from 'lucide-react';
import BudgetFilters from '../components/budgets/BudgetFilters';
import BudgetList from '../components/budgets/BudgetList';
import BudgetModal from '../components/budgets/BudgetModal';
import DeleteBudgetConfirmation from '../components/budgets/DeleteBudgetConfirmation';
import AlertMessage from '../components/common/AlertMessage';
import { getDefaultBudgetPeriod, useBudgets } from '../hooks/useBudgets';
import { formatCurrency } from '../utils/formatters';

export default function Budgets() {
  const defaultPeriod = useMemo(() => getDefaultBudgetPeriod(), []);

  const {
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
  } = useBudgets(defaultPeriod);

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingBudget, setEditingBudget] = useState(null);
  const [deletingBudget, setDeletingBudget] = useState(null);
  const [statusMessage, setStatusMessage] = useState('');

  const handleOpenCreate = () => {
    setEditingBudget(null);
    setIsModalOpen(true);
    setStatusMessage('');
  };

  const handleOpenEdit = (budget) => {
    setEditingBudget(budget);
    setIsModalOpen(true);
    setStatusMessage('');
  };

  const handleCloseModal = () => {
    setIsModalOpen(false);
    setEditingBudget(null);
  };

  const handleSaveBudget = async (formData) => {
    const targetMonth = Number(formData.month);
    const targetYear = Number(formData.year);
    const targetId = editingBudget?.budgetId || editingBudget?.id;

    if (targetId) {
      await editBudget(targetId, formData);
      setStatusMessage('Budget updated successfully.');
    } else {
      await addBudget(formData);
      setStatusMessage('Budget created successfully.');
    }

    if (targetMonth !== period.month || targetYear !== period.year) {
      changePeriod({ month: targetMonth, year: targetYear });
    }
    handleCloseModal();
  };

  const handleConfirmDelete = async (budgetId) => {
    await removeBudget(budgetId);
    setDeletingBudget(null);
    setStatusMessage('Budget deleted successfully.');
  };

  const remainingToneClass =
    overview.totalRemaining < 0 ? 'text-red-700' : 'text-slate-900';

  return (
    <div className="space-y-5">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold text-slate-900">Budgets</h1>
          <p className="text-sm text-slate-600">
            Set monthly category spending limits and track actual expenses against each target.
          </p>
        </div>

        <button
          type="button"
          onClick={handleOpenCreate}
          className="inline-flex items-center justify-center gap-1.5 rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 self-start sm:self-auto cursor-pointer"
        >
          <Plus className="w-4 h-4" />
          Add Budget
        </button>
      </div>

      <AlertMessage type="success" message={statusMessage} />

      {error && (
        <div className="space-y-2">
          <AlertMessage type="error" message={error} />
          <div>
            <button
              type="button"
              onClick={refetch}
              className="rounded-md border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 cursor-pointer"
            >
              Retry
            </button>
          </div>
        </div>
      )}

      <BudgetFilters
        period={period}
        defaultPeriod={defaultPeriod}
        isLoading={isLoading}
        onPeriodChange={changePeriod}
        onReset={resetPeriod}
      />

      <section aria-label="Monthly budget overview" className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="rounded-lg border border-slate-200 bg-white p-4">
          <p className="text-xs font-medium text-slate-500">Total Budgets</p>
          <p className="mt-1.5 text-lg font-semibold text-slate-900 tabular-nums">
            {isLoading ? '—' : overview.totalBudgets}
          </p>
        </div>
        <div className="rounded-lg border border-slate-200 bg-white p-4">
          <p className="text-xs font-medium text-slate-500">Total Allocated</p>
          <p className="mt-1.5 text-lg font-semibold text-slate-900 tabular-nums break-words">
            {isLoading ? '—' : formatCurrency(overview.totalAllocated)}
          </p>
        </div>
        <div className="rounded-lg border border-slate-200 bg-white p-4">
          <p className="text-xs font-medium text-slate-500">Total Spent</p>
          <p className="mt-1.5 text-lg font-semibold text-slate-900 tabular-nums break-words">
            {isLoading ? '—' : formatCurrency(overview.totalSpent)}
          </p>
        </div>
        <div className="rounded-lg border border-slate-200 bg-white p-4">
          <p className="text-xs font-medium text-slate-500">Total Remaining</p>
          <p className={`mt-1.5 text-lg font-semibold tabular-nums break-words ${remainingToneClass}`}>
            {isLoading ? '—' : formatCurrency(overview.totalRemaining)}
          </p>
        </div>
      </section>

      <BudgetList
        budgets={budgetStatuses}
        period={period}
        isLoading={isLoading}
        onAdd={handleOpenCreate}
        onEdit={handleOpenEdit}
        onDelete={setDeletingBudget}
      />

      <BudgetModal
        isOpen={isModalOpen}
        initialData={editingBudget}
        defaultPeriod={period}
        onClose={handleCloseModal}
        onSubmit={handleSaveBudget}
      />

      <DeleteBudgetConfirmation
        budget={deletingBudget}
        onConfirm={handleConfirmDelete}
        onCancel={() => setDeletingBudget(null)}
      />
    </div>
  );
}
