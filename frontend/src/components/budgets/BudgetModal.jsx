import { useEffect } from 'react';
import { X } from 'lucide-react';
import BudgetForm from './BudgetForm';

export default function BudgetModal({
  isOpen,
  initialData = null,
  defaultPeriod,
  onClose,
  onSubmit,
}) {
  useEffect(() => {
    if (!isOpen) {
      return undefined;
    }

    const handleKeyDown = (event) => {
      if (event.key === 'Escape') {
        onClose();
      }
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [isOpen, onClose]);

  if (!isOpen) {
    return null;
  }

  const title = initialData?.budgetId || initialData?.id ? 'Edit Budget' : 'Add Budget';

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 px-4 py-6"
      role="dialog"
      aria-modal="true"
      aria-labelledby="budget-modal-title"
    >
      <div className="w-full max-w-md rounded-lg border border-slate-200 bg-white p-6">
        <div className="flex items-center justify-between pb-4 mb-4 border-b border-slate-200">
          <h2 id="budget-modal-title" className="text-base font-semibold text-slate-900">
            {title}
          </h2>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close modal"
            className="rounded-md p-1 text-slate-500 hover:bg-slate-100 hover:text-slate-700 cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <BudgetForm
          initialData={initialData}
          defaultPeriod={defaultPeriod}
          onSubmit={onSubmit}
          onCancel={onClose}
        />
      </div>
    </div>
  );
}
