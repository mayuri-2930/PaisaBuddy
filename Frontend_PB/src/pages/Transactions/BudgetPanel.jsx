import React, { useEffect, useState } from 'react';
import { getBudgets, saveBudget, deleteBudget } from '../../services/budgetService';
import { apiErrorMessage } from '../../utils/apiError';
import { formatCurrency } from '../../utils/dateFormatter';

const currentMonth = () => new Date().toISOString().slice(0, 7);

export default function BudgetPanel() {
  const [month, setMonth] = useState(currentMonth());
  const [category, setCategory] = useState('');
  const [amount, setAmount] = useState('');
  const [budgets, setBudgets] = useState([]);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const refresh = async () => {
    setLoading(true);
    try {
      const result = await getBudgets(month);
      setBudgets(Array.isArray(result) ? result : []);
      setError('');
    } catch (requestError) {
      setError(apiErrorMessage(requestError, 'Could not load budgets.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { refresh(); }, [month]);

  const submit = async (event) => {
    event.preventDefault();
    if (!amount || Number(amount) <= 0) {
      setError('Enter a positive budget amount.');
      return;
    }
    setBusy(true);
    setError('');
    try {
      await saveBudget({ month, category: category.trim() || null, amount });
      setAmount('');
      await refresh();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, 'Could not save this budget.'));
    } finally {
      setBusy(false);
    }
  };

  const remove = async (budget) => {
    if (!window.confirm(`Remove the ${budget.category || 'overall'} budget for ${budget.month}?`)) return;
    setBusy(true);
    try {
      await deleteBudget(budget.id);
      await refresh();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, 'Could not remove this budget.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <section className="space-y-4 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900/60">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-lg font-semibold text-slate-800 dark:text-slate-100">Monthly budgets</h2>
          <p className="text-sm text-slate-500 dark:text-slate-400">Set one overall limit and optional category limits.</p>
        </div>
        <input aria-label="Budget month" type="month" value={month} onChange={event => setMonth(event.target.value)}
          className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-900 dark:text-white" />
      </div>

      <form onSubmit={submit} className="grid grid-cols-1 gap-3 sm:grid-cols-[1fr_1fr_auto]">
        <input maxLength="100" placeholder="Category (leave blank for overall)" value={category} onChange={event => setCategory(event.target.value)}
          className="rounded-lg border border-slate-200 bg-white px-3 py-2.5 text-sm dark:border-slate-700 dark:bg-slate-900 dark:text-white" />
        <input required type="number" min="0.01" step="0.01" placeholder="Budget amount (₹)" value={amount} onChange={event => setAmount(event.target.value)}
          className="rounded-lg border border-slate-200 bg-white px-3 py-2.5 text-sm dark:border-slate-700 dark:bg-slate-900 dark:text-white" />
        <button disabled={busy} className="rounded-lg bg-slate-900 px-4 py-2.5 text-sm font-semibold text-white disabled:opacity-60 dark:bg-teal-600">{busy ? 'Saving…' : 'Save budget'}</button>
      </form>
      {error && <p role="alert" className="text-sm text-rose-600 dark:text-rose-300">{error}</p>}

      {loading ? <p className="py-3 text-sm text-slate-500">Loading budgets…</p> : budgets.length === 0 ? (
        <p className="rounded-xl border border-dashed border-slate-200 px-4 py-6 text-center text-sm text-slate-500 dark:border-slate-700">No budgets for {month} yet.</p>
      ) : (
        <div className="grid grid-cols-1 gap-3 lg:grid-cols-2">
          {budgets.map(budget => {
            const progress = Math.min(Number(budget.usagePercent || 0), 100);
            return <article key={budget.id} className="rounded-xl border border-slate-100 bg-slate-50 p-4 dark:border-slate-800 dark:bg-slate-950/40">
              <div className="flex items-start justify-between gap-3">
                <div><h3 className="font-medium text-slate-800 dark:text-slate-100">{budget.category || 'Overall'}</h3>
                  <p className="mt-1 text-xs text-slate-500">Spent {formatCurrency(budget.spent)} of {formatCurrency(budget.amount)}</p></div>
                <button type="button" disabled={busy} onClick={() => remove(budget)} className="text-xs font-medium text-rose-600 hover:underline disabled:opacity-50">Remove</button>
              </div>
              <div className="mt-3 h-2 overflow-hidden rounded-full bg-slate-200 dark:bg-slate-800">
                <div className={`h-full rounded-full ${budget.overspent ? 'bg-rose-500' : 'bg-emerald-500'}`} style={{ width: `${progress}%` }} />
              </div>
              <div className="mt-2 flex justify-between gap-2 text-xs text-slate-500 dark:text-slate-400">
                <span>{Number(budget.usagePercent).toFixed(1)}% used</span>
                <span className={budget.overspent ? 'font-semibold text-rose-600' : ''}>
                  {budget.overspent ? `Over by ${formatCurrency(Math.abs(budget.remaining))}` : `${formatCurrency(budget.remaining)} remaining`}
                </span>
              </div>
            </article>;
          })}
        </div>
      )}
    </section>
  );
}
