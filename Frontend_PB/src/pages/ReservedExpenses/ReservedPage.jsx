// src/pages/ReservedExpenses/ReservedPage.jsx
// Issue 6: Remove "Upcoming" summary card. Keep only "This Month" and "Paid This Month".
// When paying: remove from This Month count, add to Paid This Month count.
import React, { useState, useEffect } from 'react';
import { getReservedList, markReservedPaid, deleteReserved } from '../../services/reservedService';
import ReservedList from './ReservedList';
import AddReservedForm from './AddReservedForm';
import Card from '../../components/Card';
import { formatCurrency } from '../../utils/dateFormatter';
import { Lock, CheckCircle2 } from 'lucide-react';
import { apiErrorMessage } from '../../utils/apiError';

const ReservedPage = () => {
  const [reserved, setReserved] = useState([]);
  const [refresh, setRefresh] = useState(0);
  const [error, setError] = useState('');
  const [busyAction, setBusyAction] = useState(null);

  useEffect(() => {
    const fetch = async () => {
      try {
        const data = await getReservedList();
        setReserved(Array.isArray(data) ? data : []);
        setError('');
      } catch (err) {
        setError(apiErrorMessage(err, 'Could not load reserved expenses.'));
      }
    };
    fetch();
  }, [refresh]);

  const handlePay = async (id) => {
    if (busyAction) return;
    setBusyAction({ id, action: 'pay' });
    try {
      await markReservedPaid(id);
      setError('');
      setRefresh(prev => prev + 1);
    } catch (err) {
      setError(apiErrorMessage(err, 'Could not record this payment.'));
    } finally {
      setBusyAction(null);
    }
  };

  const handleDelete = async (id) => {
    if (busyAction) return;
    setBusyAction({ id, action: 'delete' });
    try {
      await deleteReserved(id);
      setError('');
      setRefresh(prev => prev + 1);
    } catch (err) {
      setError(apiErrorMessage(err, 'Could not delete this reserved expense.'));
    } finally {
      setBusyAction(null);
    }
  };

  const now = new Date();
  const monthKey = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
  const isDueThisMonth = (item) => item.status !== 'PAID' && item.dueDate?.slice(0, 7) === monthKey;

  // Include only unpaid reservations due this month in the dashboard-like summary.
  const currentMonthTotal = reserved
    .filter(isDueThisMonth)
    .reduce((s, r) => s + (r.amount || 0), 0);

  const currentMonthCount = reserved.filter(isDueThisMonth).length;

  // Paid This Month = paidDate in the current month.
  const paidThisMonthTotal = reserved
    .filter(r => r.status === 'PAID' && r.paidDate?.slice(0, 7) === monthKey)
    .reduce((s, r) => s + (r.amount || 0), 0);

  const paidThisMonthCount = reserved.filter(r => {
    return r.status === 'PAID' && r.paidDate?.slice(0, 7) === monthKey;
  }).length;

  return (
    <div className="space-y-6">

      <div className="flex flex-wrap justify-between items-center gap-4">
        <h1 className="text-2xl font-bold text-slate-800 dark:text-slate-100">Reserved Expenses</h1>
        <AddReservedForm onSuccess={() => setRefresh(prev => prev + 1)} />
      </div>
      {error && <p role="alert" className="rounded-xl bg-red-50 px-4 py-3 text-sm text-red-700 dark:bg-red-950/30 dark:text-red-300">{error}</p>}

      {/* 2-card summary: This Month + Paid This Month */}
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
        <div className="rounded-2xl border border-slate-100 bg-white p-5 shadow-sm dark:border-slate-700 dark:bg-slate-800">
          <div className="flex items-center gap-2 mb-1">
            <Lock size={14} className="text-amber-500" />
            <p className="text-xs font-semibold uppercase tracking-widest text-slate-400">Reserved This Month</p>
          </div>
          <p className="text-2xl font-bold text-slate-800 dark:text-slate-100">{formatCurrency(currentMonthTotal)}</p>
          <p className="mt-0.5 text-xs text-slate-400">
            {currentMonthCount} pending · deducted from spendable balance
          </p>
        </div>

        <div className="rounded-2xl border border-slate-100 bg-white p-5 shadow-sm dark:border-slate-700 dark:bg-slate-800">
          <div className="flex items-center gap-2 mb-1">
            <CheckCircle2 size={14} className="text-emerald-500" />
            <p className="text-xs font-semibold uppercase tracking-widest text-slate-400">Paid This Month</p>
          </div>
          <p className="text-2xl font-bold text-slate-800 dark:text-slate-100">{formatCurrency(paidThisMonthTotal)}</p>
          <p className="mt-0.5 text-xs text-slate-400">
            {paidThisMonthCount} paid · moved to expense transactions
          </p>
        </div>
      </div>

      <Card>
        <ReservedList reserved={reserved} onPay={handlePay} onDelete={handleDelete} busyAction={busyAction} />
      </Card>
    </div>
  );
};

export default ReservedPage;
