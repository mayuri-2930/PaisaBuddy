import React from 'react';
import { Bar, Doughnut, Line } from 'react-chartjs-2';
import { Chart as ChartJS, CategoryScale, LinearScale, BarElement, ArcElement, PointElement, LineElement, Tooltip, Legend } from 'chart.js';
import { formatCurrency } from '../../utils/dateFormatter';

ChartJS.register(CategoryScale, LinearScale, BarElement, ArcElement, PointElement, LineElement, Tooltip, Legend);

const COLORS = ['#0f766e', '#1d4ed8', '#ea580c', '#7c3aed', '#be123c', '#65a30d', '#0891b2', '#ca8a04'];
const currencyAxis = value => `₹${Number(value).toLocaleString('en-IN', { maximumFractionDigits: 0 })}`;

function ChartCard({ title, children, empty }) {
  return <section className="min-w-0 rounded-2xl border border-slate-200 bg-white p-4 shadow-sm dark:border-slate-800 dark:bg-slate-900/60">
    <h3 className="mb-4 font-semibold text-slate-800 dark:text-slate-100">{title}</h3>
    {empty ? <p className="flex h-56 items-center justify-center text-sm text-slate-400">Add entries to see this chart.</p> : children}
  </section>;
}

export default function DashboardCharts({ dashboard, analytics }) {
  const categories = analytics?.categoryExpenses || [];
  const trends = analytics?.monthlyTrends || [];
  const goals = analytics?.goalProgress || [];
  const axisOptions = {
    responsive: true,
    maintainAspectRatio: false,
    plugins: { legend: { position: 'bottom' } },
    scales: { y: { beginAtZero: true, ticks: { callback: currencyAxis } } },
  };
  const monthLabel = key => {
    const [year, month] = key.split('-').map(Number);
    return new Date(year, month - 1, 1).toLocaleDateString('en-IN', { month: 'short', year: '2-digit' });
  };

  return <div className="grid grid-cols-1 gap-4 xl:grid-cols-2">
    <ChartCard title="Income vs expenses" empty={!dashboard?.monthlyIncome && !dashboard?.totalSpent}>
      <div className="h-60"><Bar options={axisOptions} data={{ labels: ['This month'], datasets: [
        { label: 'Income', data: [Number(dashboard?.monthlyIncome || 0)], backgroundColor: '#0f766e', borderRadius: 6 },
        { label: 'Expenses', data: [Number(dashboard?.totalSpent || 0)], backgroundColor: '#e11d48', borderRadius: 6 },
      ] }} /></div>
    </ChartCard>

    <ChartCard title="Expenses by category" empty={categories.length === 0}>
      <div className="mx-auto h-60 max-w-sm"><Doughnut options={{ responsive: true, maintainAspectRatio: false,
        plugins: { legend: { position: 'right' }, tooltip: { callbacks: { label: context => `${context.label}: ${formatCurrency(context.raw)}` } } } }}
        data={{ labels: categories.map(item => item.category), datasets: [{ data: categories.map(item => Number(item.amount)), backgroundColor: categories.map((_, i) => COLORS[i % COLORS.length]), borderWidth: 1 }] }} /></div>
    </ChartCard>

    <ChartCard title="Monthly spending trends" empty={trends.length === 0}>
      <div className="h-60"><Line options={{ ...axisOptions, scales: { ...axisOptions.scales,
        x: { grid: { display: false } } } }} data={{ labels: trends.map(item => monthLabel(item.month)), datasets: [
          { label: 'Expenses', data: trends.map(item => Number(item.expenses)), borderColor: '#e11d48', backgroundColor: '#e11d48', tension: 0.25 },
        ] }} /></div>
    </ChartCard>

    <ChartCard title="Savings goal progress" empty={goals.length === 0}>
      <div className="h-60"><Bar options={{ ...axisOptions, indexAxis: 'y', scales: { x: { stacked: true, beginAtZero: true, ticks: { callback: currencyAxis } }, y: { stacked: true } } }}
        data={{ labels: goals.map(goal => goal.title), datasets: [
          { label: 'Saved', data: goals.map(goal => Number(goal.totalSaved || 0)), backgroundColor: '#0f766e', borderRadius: 5 },
          { label: 'Remaining', data: goals.map(goal => Number(goal.remainingAmount || 0)), backgroundColor: '#cbd5e1', borderRadius: 5 },
        ] }} /></div>
    </ChartCard>
  </div>;
}
