export default function PlaceholderPage({ title, description }) {
  return (
    <div className="bg-white border border-slate-200 rounded-lg p-6">
      <h1 className="text-xl font-semibold text-slate-900">{title}</h1>
      <p className="mt-2 text-sm text-slate-500">{description}</p>
    </div>
  );
}
