export default function AuthLayout({ title, subtitle, children }) {
  return (
    <div className="min-h-screen bg-slate-50 flex flex-col justify-center px-4 py-10">
      <div className="w-full max-w-md mx-auto">
        <div className="text-center mb-6">
          <p className="text-sm font-semibold uppercase tracking-wide text-slate-500">
            Personal Finance Tracker
          </p>
          <h1 className="mt-1 text-2xl font-semibold text-slate-900">{title}</h1>
          {subtitle && <p className="mt-1.5 text-sm text-slate-600">{subtitle}</p>}
        </div>

        <div className="bg-white border border-slate-200 rounded-lg p-6 sm:p-7">
          {children}
        </div>
      </div>
    </div>
  );
}
