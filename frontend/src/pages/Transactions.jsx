import { useState } from 'react';
import { Plus } from 'lucide-react';
import AlertMessage from '../components/common/AlertMessage';
import DeleteConfirmation from '../components/transactions/DeleteConfirmation';
import TransactionFilters from '../components/transactions/TransactionFilters';
import TransactionList from '../components/transactions/TransactionList';
import TransactionModal from '../components/transactions/TransactionModal';
import { useTransactions } from '../hooks/useTransactions';

export default function Transactions() {
  const {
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
  } = useTransactions();

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingTransaction, setEditingTransaction] = useState(null);
  const [deletingTransaction, setDeletingTransaction] = useState(null);
  const [statusMessage, setStatusMessage] = useState('');

  const handleOpenCreate = () => {
    setEditingTransaction(null);
    setIsModalOpen(true);
    setStatusMessage('');
  };

  const handleOpenEdit = (transaction) => {
    setEditingTransaction(transaction);
    setIsModalOpen(true);
    setStatusMessage('');
  };

  const handleCloseModal = () => {
    setIsModalOpen(false);
    setEditingTransaction(null);
  };

  const handleSaveTransaction = async (formData) => {
    if (editingTransaction?.id) {
      await editTransaction(editingTransaction.id, formData);
      setStatusMessage('Transaction updated successfully.');
    } else {
      await addTransaction(formData);
      setStatusMessage('Transaction added successfully.');
    }
    handleCloseModal();
  };

  const handleConfirmDelete = async (id) => {
    await removeTransaction(id);
    setDeletingTransaction(null);
    setStatusMessage('Transaction deleted successfully.');
  };

  return (
    <div className="space-y-5">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold text-slate-900">Transactions</h1>
          <p className="text-sm text-slate-600">
            Record, filter, and manage your income and expense entries.
          </p>
        </div>

        <button
          type="button"
          onClick={handleOpenCreate}
          className="inline-flex items-center justify-center gap-1.5 rounded-md bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-800 self-start sm:self-auto cursor-pointer"
        >
          <Plus className="w-4 h-4" />
          Add Transaction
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

      <TransactionFilters
        filters={filters}
        hasActiveFilters={hasActiveFilters}
        isLoading={isLoading}
        onApply={applyFilters}
        onClear={clearFilters}
      />

      <TransactionList
        transactions={transactions}
        isLoading={isLoading}
        hasActiveFilters={hasActiveFilters}
        onClearFilters={clearFilters}
        onEdit={handleOpenEdit}
        onDelete={setDeletingTransaction}
      />

      <TransactionModal
        isOpen={isModalOpen}
        initialData={editingTransaction}
        onClose={handleCloseModal}
        onSubmit={handleSaveTransaction}
      />

      <DeleteConfirmation
        transaction={deletingTransaction}
        onConfirm={handleConfirmDelete}
        onCancel={() => setDeletingTransaction(null)}
      />
    </div>
  );
}
