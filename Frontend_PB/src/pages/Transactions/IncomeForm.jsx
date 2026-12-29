import React, { useState } from 'react';
import { addCredit } from '../../services/transactionService';
import { apiErrorMessage } from '../../utils/apiError';

const INCOME_SOURCES = ['Freelance', 'Business', 'Internship', 'Interest', 'Other'];
const today = () => new Date().toISOString().slice(0, 10);

export default function IncomeForm({ onSuccess }) {
  const [form, setForm] = useState({ amount: '', category: 'Freelance', description: '', date: today() });
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const update = (key, value) => setForm(current => ({ ...current, [key]: value }));

  const submit = async (event) => {
    event.preventDefault();
    setError('');
    if (!form.amount || Number(form.amount) <= 0 || !form.category.trim()) {
      setError('Enter a positive income amount and source.');
      return;
    }
    setLoading(true);
    try {
      await addCredit({
        amount: form.amount,
        category: form.category.trim(),
        description: form.description.trim() || form.category.trim(),
        date: form.date,
      });
      setForm({ amount: '', category: 'Freelance', description: '', date: today() });
      onSuccess?.();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, 'Could not add this income entry.'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <form onSubmit={submit} className="space-y-3 rounded-xl border border-emerald-200 bg-emerald-50/60 p-4 dark:border-emerald-900/50 dark:bg-emerald-950/20">
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 xl:grid-cols-4">
        <label className="text-xs font-medium text-slate-600 dark:text-slate-300">
          Income amount (₹)
          <input required type="number" min="0.01" step="0.01" value={form.amount}
            onChange={event => update('amount', event.target.value)}
            className="mt-1 w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-900 dark:text-white" />
        </label>
        <label className="text-xs font-medium text-slate-600 dark:text-slate-300">
          Source
          <input required list="income-source-options" maxLength="100" value={form.category}
            onChange={event => update('category', event.target.value)}
            className="mt-1 w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-900 dark:text-white" />
          <datalist id="income-source-options">{INCOME_SOURCES.map(source => <option key={source} value={source} />)}</datalist>
        </label>
        <label className="text-xs font-medium text-slate-600 dark:text-slate-300">
          Description
          <input maxLength="255" value={form.description} onChange={event => update('description', event.target.value)}
            className="mt-1 w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-900 dark:text-white" />
        </label>
        <label className="text-xs font-medium text-slate-600 dark:text-slate-300">
          Received on
          <input required type="date" value={form.date} onChange={event => update('date', event.target.value)}
            className="mt-1 w-full rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-900 dark:text-white" />
        </label>
      </div>
      <div className="flex flex-wrap items-center justify-between gap-3">
        <p className="text-xs text-slate-500 dark:text-slate-400">
          Recurring salary is managed as Monthly Income in your profile. Salary credits are excluded from the extra-income total to avoid counting that baseline twice.
        </p>
        <button disabled={loading} className="rounded-lg bg-emerald-700 px-4 py-2 text-sm font-semibold text-white disabled:opacity-60 dark:bg-emerald-600">
          {loading ? 'Saving…' : 'Add income'}
        </button>
      </div>
      {error && <p role="alert" className="text-sm text-rose-600 dark:text-rose-300">{error}</p>}
    </form>
  );
}
