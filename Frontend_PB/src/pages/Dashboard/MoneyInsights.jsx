import React from 'react';
import { Lightbulb } from 'lucide-react';

const styles = {
  WARNING: 'border-rose-200 bg-rose-50 text-rose-800 dark:border-rose-900/50 dark:bg-rose-950/20 dark:text-rose-200',
  NOTICE: 'border-amber-200 bg-amber-50 text-amber-900 dark:border-amber-900/50 dark:bg-amber-950/20 dark:text-amber-100',
  INFO: 'border-sky-200 bg-sky-50 text-sky-900 dark:border-sky-900/50 dark:bg-sky-950/20 dark:text-sky-100',
  POSITIVE: 'border-emerald-200 bg-emerald-50 text-emerald-900 dark:border-emerald-900/50 dark:bg-emerald-950/20 dark:text-emerald-100',
};

export default function MoneyInsights({ insights = [], loading, error }) {
  return <section className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900/60">
    <div className="mb-3 flex items-center gap-2">
      <Lightbulb size={17} className="text-amber-500" />
      <h2 className="font-semibold text-slate-800 dark:text-slate-100">Money insights</h2>
    </div>
    {loading ? <p className="text-sm text-slate-500">Checking this month…</p>
      : error ? <p role="alert" className="text-sm text-rose-600 dark:text-rose-300">{error}</p>
      : insights.length === 0 ? <p className="text-sm text-slate-500 dark:text-slate-400">No spending or budget patterns need attention right now.</p>
      : <ul className="grid grid-cols-1 gap-2 lg:grid-cols-2">
        {insights.map((insight, index) => <li key={`${insight.code}-${index}`} className={`rounded-xl border px-3 py-2.5 ${styles[insight.severity] || styles.INFO}`}>
          <p className="text-sm font-semibold">{insight.title}</p>
          <p className="mt-0.5 text-xs opacity-90">{insight.message}</p>
        </li>)}
      </ul>}
    <p className="mt-3 text-xs text-slate-400">Rule-based educational observations, not personalized investment advice.</p>
  </section>;
}
