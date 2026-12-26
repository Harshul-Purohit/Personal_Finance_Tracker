const summaryPlaceholders = [
  { label: 'Total Income', value: '—', note: 'Connected in Phase 6' },
  { label: 'Total Expenses', value: '—', note: 'Connected in Phase 6' },
  { label: 'Current Balance', value: '—', note: 'Connected in Phase 6' },
];

export default function DashboardWireframe() {
  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2">
        <div>
          <h1 className="text-xl font-semibold text-slate-900">Dashboard Overview</h1>
          <p className="text-sm text-slate-500">
            Structural wireframe for income, expenses, charts, and recent activity.
          </p>
        </div>
        <div className="text-xs text-slate-500 border border-slate-200 bg-white rounded-md px-3 py-1.5 self-start sm:self-auto">
          Date Range: Wireframe Placeholder
        </div>
      </div>

      {/* Summary Row */}
      <section aria-label="Financial summary placeholders" className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        {summaryPlaceholders.map((item) => (
          <div
            key={item.label}
            className="bg-white border border-slate-200 rounded-lg p-4"
          >
            <p className="text-xs font-medium uppercase tracking-wide text-slate-500">
              {item.label}
            </p>
            <p className="mt-2 text-2xl font-semibold text-slate-900">{item.value}</p>
            <p className="mt-1 text-xs text-slate-400">{item.note}</p>
          </div>
        ))}
      </section>

      {/* Main Analytics Wireframe Grid */}
      <section className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <div className="bg-white border border-slate-200 rounded-lg p-5">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-sm font-semibold text-slate-900">Monthly Income vs. Expenses</h2>
            <span className="text-xs text-slate-400">Bar Chart Area</span>
          </div>
          <div className="h-56 border border-dashed border-slate-300 rounded-md bg-slate-50 flex items-center justify-center text-sm text-slate-400">
            Recharts bar chart will render here in Phase 7
          </div>
        </div>

        <div className="bg-white border border-slate-200 rounded-lg p-5">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-sm font-semibold text-slate-900">Expense Breakdown by Category</h2>
            <span className="text-xs text-slate-400">Pie Chart Area</span>
          </div>
          <div className="h-56 border border-dashed border-slate-300 rounded-md bg-slate-50 flex items-center justify-center text-sm text-slate-400">
            Recharts pie chart will render here in Phase 7
          </div>
        </div>
      </section>

      {/* Recent Transactions Wireframe Table */}
      <section className="bg-white border border-slate-200 rounded-lg overflow-hidden">
        <div className="px-5 py-4 border-b border-slate-200 flex items-center justify-between">
          <h2 className="text-sm font-semibold text-slate-900">Recent Transactions</h2>
          <span className="text-xs text-slate-400">Connected in Phase 4 &amp; 5</span>
        </div>
        <div className="p-6 text-center text-sm text-slate-500">
          Transaction history table placeholder. No transaction data is loaded in Phase 0.
        </div>
      </section>
    </div>
  );
}
