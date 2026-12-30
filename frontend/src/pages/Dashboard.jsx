import { Link, useNavigate } from 'react-router-dom';
import { LogOut } from 'lucide-react';
import CategoryPieChart from '../components/dashboard/CategoryPieChart';
import DashboardFilters from '../components/dashboard/DashboardFilters';
import MonthlyTrendChart from '../components/dashboard/MonthlyTrendChart';
import SummaryCards from '../components/dashboard/SummaryCards';
import { useAuth } from '../hooks/useAuth';
import { useDashboard } from '../hooks/useDashboard';

export default function Dashboard() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const {
    filters,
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
  } = useDashboard();

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  const isAnyLoading = summaryLoading || monthlyLoading || categoriesLoading;

  return (
    <div className="space-y-6">
      <section className="bg-white border border-slate-200 rounded-lg p-5 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <p className="text-xs font-medium uppercase tracking-wide text-slate-500">
            Financial Dashboard
          </p>
          <h1 className="mt-1 text-xl font-semibold text-slate-900">
            Welcome, {user?.name || user?.email}
          </h1>
          <p className="mt-0.5 text-sm text-slate-600">
            Signed in as <span className="font-medium text-slate-800">{user?.email}</span>
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <Link
            to="/transactions"
            className="rounded-md bg-slate-900 px-3.5 py-2 text-sm font-medium text-white hover:bg-slate-800"
          >
            Manage Transactions
          </Link>
          <Link
            to="/budgets"
            className="rounded-md border border-slate-300 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            Budgets
          </Link>
          <button
            type="button"
            onClick={handleLogout}
            className="inline-flex items-center justify-center gap-1.5 rounded-md border border-slate-300 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 cursor-pointer"
          >
            <LogOut className="w-4 h-4" />
            Log out
          </button>
        </div>
      </section>

      <DashboardFilters
        filters={filters}
        isLoading={isAnyLoading}
        onApply={applyFilters}
        onClear={clearFilters}
      />

      <SummaryCards
        summary={summary}
        isLoading={summaryLoading}
        error={summaryError}
        onRetry={retryAll}
      />

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <MonthlyTrendChart
          data={monthly}
          isLoading={monthlyLoading}
          error={monthlyError}
          onRetry={retryAll}
        />

        <CategoryPieChart
          data={categories}
          categoryType={categoryType}
          onCategoryTypeChange={setCategoryType}
          isLoading={categoriesLoading}
          error={categoriesError}
          onRetry={retryAll}
        />
      </div>
    </div>
  );
}
