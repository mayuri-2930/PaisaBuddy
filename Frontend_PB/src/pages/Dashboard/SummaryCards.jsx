import React from 'react';
import { formatCurrency } from '../../utils/dateFormatter';

const cards = [
  { key: 'monthlyIncome', label: 'Monthly income', value: data => formatCurrency(data.monthlyIncome), tone: 'text-emerald-700 dark:text-emerald-300' },
  { key: 'totalSpent', label: 'Monthly expenses', value: data => formatCurrency(data.totalSpent), tone: 'text-rose-700 dark:text-rose-300' },
  { key: 'totalReserved', label: 'Unpaid reserved', value: data => formatCurrency(data.totalReserved), tone: 'text-amber-700 dark:text-amber-300' },
  { key: 'availableBalance', label: 'Available balance', value: data => formatCurrency(data.availableBalance), tone: 'text-slate-800 dark:text-slate-100' },
  { key: 'spendable', label: 'Spendable now', value: data => formatCurrency(data.spendable), tone: 'text-teal-700 dark:text-teal-300' },
  { key: 'savingsRatePercent', label: 'Monthly savings rate', value: data => `${Number(data.savingsRatePercent || 0).toFixed(1)}%`, tone: 'text-indigo-700 dark:text-indigo-300' },
  { key: 'budgetUsagePercent', label: 'Budget usage', value: data => data.hasBudget ? `${Number(data.budgetUsagePercent || 0).toFixed(1)}%` : 'No budget set', tone: 'text-violet-700 dark:text-violet-300' },
  { key: 'goalSaved', label: 'Saved toward goals this month', value: data => formatCurrency(data.goalSaved), tone: 'text-sky-700 dark:text-sky-300' },
];

export default function SummaryCards({ dashboard = {} }) {
  return <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 xl:grid-cols-4">
    {cards.map(card => <article key={card.key} className={`rounded-2xl border p-4 shadow-sm ${card.key === 'spendable' ? 'border-teal-200 bg-teal-50 dark:border-teal-900/50 dark:bg-teal-950/20' : 'border-slate-200 bg-white dark:border-slate-800 dark:bg-slate-900/60'}`}>
      <p className="text-xs font-semibold uppercase tracking-wide text-slate-500 dark:text-slate-400">{card.label}</p>
      <p className={`mt-2 text-2xl font-bold tabular-nums ${card.tone}`}>{card.value(dashboard)}</p>
      {card.key === 'budgetUsagePercent' && dashboard.hasBudget && <p className={`mt-1 text-xs ${dashboard.budgetOverspent ? 'text-rose-600' : 'text-slate-500'}`}>
        {dashboard.budgetOverspent ? `Over by ${formatCurrency(Math.abs(dashboard.budgetRemaining || 0))}` : `${formatCurrency(dashboard.budgetRemaining || 0)} remaining`}
      </p>}
    </article>)}
  </div>;
}
