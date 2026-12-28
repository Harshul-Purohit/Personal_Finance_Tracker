import { useNavigate } from 'react-router-dom';
import { LogOut } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';

export default function Dashboard() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  return (
    <div className="space-y-6">
      <section className="bg-white border border-slate-200 rounded-lg p-6 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <p className="text-xs font-medium uppercase tracking-wide text-slate-500">
            Authenticated Workspace
          </p>
          <h1 className="mt-1 text-xl font-semibold text-slate-900">
            Welcome, {user?.name || user?.email}
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            Signed in as <span className="font-medium text-slate-800">{user?.email}</span>
          </p>
        </div>

        <button
          type="button"
          onClick={handleLogout}
          className="inline-flex items-center justify-center gap-2 rounded-md border border-slate-300 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 self-start sm:self-auto cursor-pointer"
        >
          <LogOut className="w-4 h-4" />
          Log out
        </button>
      </section>

      <section className="bg-white border border-slate-200 rounded-lg p-6">
        <h2 className="text-base font-semibold text-slate-900">Dashboard Overview</h2>
        <p className="mt-2 text-sm text-slate-600 leading-relaxed">
          Your account authentication is active. Financial summaries, transaction management,
          analytics charts, and monthly budget tracking will be connected to this dashboard in
          upcoming phases.
        </p>
      </section>
    </div>
  );
}
