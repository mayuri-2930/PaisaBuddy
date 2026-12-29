import React, { useEffect, useState } from 'react';
import { getTransactions } from '../../services/transactionService';
import { getGoals } from '../../services/goalService';
import { getDashboard } from '../../services/dashboardService';
import TransactionList from './TransactionList';
import AddTransactionForm from './AddTransactionForm';
import IncomeForm from './IncomeForm';
import GoalPanel from './GoalPanel';
import BudgetPanel from './BudgetPanel';
import { apiErrorMessage } from '../../utils/apiError';
import { formatCurrency } from '../../utils/dateFormatter';

const TransactionPage = () => {
  const [dashboard, setDashboard] = useState(null);
  const [transactions, setTransactions] = useState([]);
  const [goals, setGoals] = useState([]);
  const [draft, setDraft] = useState({ type: '', category: '', search: '', from: '', to: '' });
  const [filters, setFilters] = useState({});
  const [refresh, setRefresh] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let cancelled = false;
    const fetchData = async () => {
      setLoading(true);
      try {
        const params = Object.fromEntries(Object.entries(filters).filter(([, value]) => value));
        const [dashboardData, transactionData, goalData] = await Promise.all([
          getDashboard(), getTransactions(params), getGoals(),
        ]);
        if (cancelled) return;
        setDashboard(dashboardData || null);
        setTransactions(Array.isArray(transactionData) ? transactionData : []);
        setGoals(Array.isArray(goalData) ? goalData : []);
        setError('');
      } catch (requestError) {
        if (!cancelled) setError(apiErrorMessage(requestError, 'Could not load your money data.'));
      } finally {
        if (!cancelled) setLoading(false);
      }
    };
    fetchData();
    return () => { cancelled = true; };
  }, [refresh, filters]);

  const changed = () => setRefresh(current => current + 1);
  const applyFilters = (event) => {
    event.preventDefault();
    setFilters({ ...draft });
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-slate-800 dark:text-slate-100">My Money</h1>
          <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">Manage income, expenses, budgets and savings goals.</p>
        </div>
        {dashboard && <div className="rounded-xl bg-teal-50 px-4 py-3 text-sm dark:bg-teal-950/30">
          <span className="text-slate-500 dark:text-slate-400">Spendable now </span>
          <strong className="text-teal-800 dark:text-teal-200">{formatCurrency(dashboard.spendable)}</strong>
        </div>}
      </div>

      {error && <p role="alert" className="rounded-xl bg-red-50 px-4 py-3 text-sm text-red-700 dark:bg-red-950/30 dark:text-red-300">{error}</p>}

      <section className="space-y-3 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900/60">
        <h2 className="font-semibold text-slate-800 dark:text-slate-100">Add an expense</h2>
        <AddTransactionForm onSuccess={changed} spendableBalance={Number(dashboard?.spendable || 0)} />
      </section>

      <section className="space-y-3 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900/60">
        <div>
          <h2 className="font-semibold text-slate-800 dark:text-slate-100">Add income</h2>
          <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">Record one-off income sources; update recurring monthly salary in Profile.</p>
        </div>
        <IncomeForm onSuccess={changed} />
      </section>

      <BudgetPanel />

      <div className="grid grid-cols-1 gap-6 xl:grid-cols-[1.2fr_0.8fr]">
        <section className="min-w-0 rounded-2xl border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900/60">
          <div className="mb-4">
            <h2 className="font-semibold text-slate-800 dark:text-slate-100">Income and expense history</h2>
            <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">Search, filter, edit or remove your entries.</p>
          </div>
          <form onSubmit={applyFilters} className="mb-4 grid grid-cols-1 gap-2 sm:grid-cols-2 xl:grid-cols-5">
            <select value={draft.type} onChange={event => setDraft(value => ({ ...value, type: event.target.value }))}
              className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-900 dark:text-white">
              <option value="">Income and expenses</option><option value="CREDIT">Income</option><option value="DEBIT">Expenses</option>
            </select>
            <input maxLength="100" placeholder="Category/source" value={draft.category}
              onChange={event => setDraft(value => ({ ...value, category: event.target.value }))}
              className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-900 dark:text-white" />
            <input placeholder="Search description" value={draft.search}
              onChange={event => setDraft(value => ({ ...value, search: event.target.value }))}
              className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-900 dark:text-white" />
            <div className="flex gap-2">
              <input aria-label="From date" type="date" value={draft.from}
                onChange={event => setDraft(value => ({ ...value, from: event.target.value }))}
                className="min-w-0 w-full rounded-lg border border-slate-200 bg-white px-2 py-2 text-sm dark:border-slate-700 dark:bg-slate-900 dark:text-white" />
              <input aria-label="To date" type="date" value={draft.to}
                onChange={event => setDraft(value => ({ ...value, to: event.target.value }))}
                className="min-w-0 w-full rounded-lg border border-slate-200 bg-white px-2 py-2 text-sm dark:border-slate-700 dark:bg-slate-900 dark:text-white" />
            </div>
            <button className="rounded-lg bg-slate-900 px-4 py-2 text-sm font-semibold text-white dark:bg-teal-600">Apply filters</button>
          </form>
          {loading ? <p className="py-10 text-center text-sm text-slate-500">Loading transactions…</p>
            : <TransactionList transactions={transactions} onChanged={changed} />}
        </section>

        <GoalPanel goals={goals} loading={loading} spendableBalance={Number(dashboard?.spendable || 0)} onGoalsUpdated={changed} />
      </div>
    </div>
  );
};

export default TransactionPage;
