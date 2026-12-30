export default function AlertMessage({ type = 'error', message }) {
  if (!message) {
    return null;
  }

  const styles =
    type === 'success'
      ? 'bg-emerald-50 border-emerald-200 text-emerald-800'
      : 'bg-red-50 border-red-200 text-red-800';

  return (
    <div
      role={type === 'success' ? 'status' : 'alert'}
      className={`border rounded-md px-3.5 py-2.5 text-sm ${styles}`}
    >
      {message}
    </div>
  );
}
