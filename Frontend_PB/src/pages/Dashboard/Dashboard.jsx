// src/pages/Dashboard/Dashboard.jsx
import React, { useState, useEffect } from 'react';
import { useAuth } from '../../contexts/AuthContext';
import { getDashboard, getDashboardAnalytics, getMoneyInsights } from '../../services/dashboardService';
import { getReservedList } from '../../services/reservedService';

import DashboardHeader from './DashboardHeader';
import SummaryCards from './SummaryCards';
import DashboardCharts from './DashboardCharts';
import MoneyInsights from './MoneyInsights';
import RecentTransactions from './RecentTransactions';
import GoalProgressCard from './GoalProgressCard';

import AddTransactionForm from '../Transactions/AddTransactionForm';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import { Lock } from 'lucide-react';
import { formatCurrency, formatDate } from '../../utils/dateFormatter';
import { apiErrorMessage } from '../../utils/apiError';

const STATUS_STYLES = {
  PAID:      'text-[#3F8C5E] dark:text-[#6FCB94]',
  UPCOMING:  'text-[#1B2A4A] dark:text-[#A9B6D6]',
  OVERDUE:   'text-[#C0473F]',
  DUE_TODAY: 'text-[#E8A23C]',
  PENDING:   'text-[#9C9486] dark:text-[#7E8499]',
};

function getDerivedStatus(r) {
  if (r.status === 'PAID')     return 'PAID';
  if (!r.dueDate) return r.status === 'UPCOMING' ? 'UPCOMING' : 'PENDING';
  const today = new Date(); today.setHours(0, 0, 0, 0);
  const due   = new Date(r.dueDate); due.setHours(0, 0, 0, 0);
  const diff  = Math.floor((due - today) / 86400000);
  if (diff < 0)   return 'OVERDUE';
  if (r.status === 'UPCOMING' && diff > 0) return 'UPCOMING';
  if (diff === 0) return 'DUE_TODAY';
  return 'PENDING';
}

function isCurrentMonth(dateStr) {
  if (!dateStr) return false;
  const d = new Date(dateStr);
  const now = new Date();
  return d.getFullYear() === now.getFullYear() && d.getMonth() === now.getMonth();
}

const Dashboard = () => {
  const { user } = useAuth();

  const [dashboard, setDashboard]       = useState(null);
  const [analytics, setAnalytics]       = useState(null);
  const [transactions, setTransactions] = useState([]);
  const [reserved, setReserved]         = useState([]);
  const [goals, setGoals]               = useState([]);
  const [insights, setInsights]         = useState([]);
  const [insightsError, setInsightsError] = useState('');
  const [loading, setLoading]           = useState(true);
  const [error, setError]               = useState(null);
  const [refresh, setRefresh]           = useState(0);

  useEffect(() => {
    const fetchData = async () => {
      setLoading(true);
      try {
        const [dash, analyticsData, reservedData, insightData] = await Promise.allSettled([
          getDashboard(), getDashboardAnalytics(), getReservedList(), getMoneyInsights()
        ]);

        if (dash.status !== 'fulfilled') throw dash.reason;

        setDashboard(dash.value);
        setAnalytics(analyticsData.status === 'fulfilled' ? analyticsData.value : null);
        setTransactions(analyticsData.status === 'fulfilled' && Array.isArray(analyticsData.value?.recentTransactions)
          ? analyticsData.value.recentTransactions : []);
        setReserved(reservedData.status === 'fulfilled' && Array.isArray(reservedData.value) ? reservedData.value : []);
        setGoals(analyticsData.status === 'fulfilled' && Array.isArray(analyticsData.value?.goalProgress)
          ? analyticsData.value.goalProgress : []);
        setInsights(insightData.status === 'fulfilled' && Array.isArray(insightData.value) ? insightData.value : []);
        setInsightsError(insightData.status === 'rejected' ? apiErrorMessage(insightData.reason, 'Insights are unavailable.') : '');
        setError(null);
      } catch (err) {
        console.error(err);
        setError(err?.response?.status === 401 || err?.response?.status === 403
          ? 'Your session expired. Please log in again.'
          : 'We could not load the dashboard right now.');
      } finally {
        setLoading(false);
      }
    };
    fetchData();
  }, [refresh]);

  if (loading) return <LoadingSkeleton type="transaction" count={5} />;
  if (error)   return (
    <div className="p-10 text-center text-[#C0473F] bg-white dark:bg-[#161B28] rounded-2xl shadow border border-[#E6DDD0] dark:border-[#2A3145]">
      {error}
    </div>
  );

  const displayName      = user?.name || user?.email?.split('@')[0] || 'User';
  const spendableBalance = Math.max(Number(dashboard?.spendable || 0), 0);

  // Reserved snapshot: PENDING items due this month only
  const currentMonthReserved = reserved.filter(
    r => r.status !== 'PAID' && isCurrentMonth(r.dueDate)
  );
  const upcomingReserved = reserved.filter(r => r.status === 'UPCOMING');
  const previewItems     = [...currentMonthReserved, ...upcomingReserved].slice(0, 4);

  return (
    <div className="space-y-6 px-1">

      <DashboardHeader userName={displayName} />

      <SummaryCards
        dashboard={dashboard}
      />

      <MoneyInsights insights={insights} error={insightsError} loading={false} />
      <DashboardCharts dashboard={dashboard} analytics={analytics} />

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">

        {/* LEFT */}
        <div className="space-y-4">
          <GoalProgressCard goals={goals} totalSavedAcrossGoals={dashboard?.goalSaved || 0} />

          {/* Reserved snapshot — this month only */}
          <div className="group rounded-2xl bg-white dark:bg-[#161B28] border border-[#E6DDD0] dark:border-[#2A3145] p-5 shadow-sm transition-all duration-300 hover:shadow-[0_18px_40px_-24px_rgba(232,162,60,0.35)]">
            <div className="flex items-center gap-2 mb-1">
              <span className="rounded-lg bg-[#FCF1DC] dark:bg-[#3A301C] p-1.5 text-[#E8A23C]">
                <Lock size={13} />
              </span>
              <p className="text-xs font-semibold uppercase tracking-[0.18em] text-[#9C9486] dark:text-[#7E8499]">
                Reserved This Month
              </p>
            </div>
            <p className="text-3xl font-serif font-bold text-[#1B2A4A] dark:text-[#EDE6DC] mb-0.5 mt-2">
              {formatCurrency(dashboard?.totalReserved || 0)}
            </p>
            <p className="text-xs text-[#9C9486] dark:text-[#7E8499] mb-4">
              Deducted from your spendable balance.
              {upcomingReserved.length > 0 && (
                <span className="ml-1 text-[#8B3A3A] dark:text-[#E8A23C] font-medium">
                  +{formatCurrency(upcomingReserved.reduce((s, r) => s + r.amount, 0))} upcoming.
                </span>
              )}
            </p>

            <div className="space-y-0">
              {previewItems.map(r => {
                const derived = getDerivedStatus(r);
                return (
                  <div key={r.id} className="flex items-center justify-between py-2.5 text-sm border-b border-[#F0E9DC] dark:border-[#2A3145] last:border-0 transition-colors duration-200 hover:bg-[#F7F3EC]/60 dark:hover:bg-[#11151F]/60 rounded-lg px-1">
                    <div className="flex-1 min-w-0">
                      <p className="text-[#1B2A4A] dark:text-[#EDE6DC] truncate font-medium">{r.title}</p>
                      <p className="text-xs text-[#9C9486] dark:text-[#7E8499]">
                        {r.status === 'PAID' && r.paidDate
                          ? `Paid ${formatDate(r.paidDate)}`
                          : r.dueDate ? `Due ${formatDate(r.dueDate)}` : ''}
                      </p>
                    </div>
                    <div className="ml-3 text-right shrink-0">
                      <p className="font-serif font-semibold text-[#1B2A4A] dark:text-[#EDE6DC]">{formatCurrency(r.amount)}</p>
                      <p className={`text-xs font-medium ${STATUS_STYLES[derived] || 'text-[#9C9486]'}`}>
                        {derived === 'PAID'      && 'Paid'}
                        {derived === 'UPCOMING'  && 'Upcoming'}
                        {derived === 'OVERDUE'   && 'Overdue'}
                        {derived === 'DUE_TODAY' && 'Due Today'}
                        {derived === 'PENDING'   && 'Pending'}
                      </p>
                    </div>
                  </div>
                );
              })}
              {previewItems.length === 0 && (
                <p className="text-xs text-[#9C9486] dark:text-[#7E8499] py-2">No reserved expenses this month.</p>
              )}
            </div>
          </div>
        </div>

        {/* RIGHT */}
        <div className="lg:col-span-2 space-y-6">
          {/* Quick Log — same logic as TransactionPage, spendable enforced */}
          <div className="rounded-2xl bg-white dark:bg-[#161B28] border border-[#E6DDD0] dark:border-[#2A3145] p-5 shadow-sm transition-all duration-300 hover:shadow-[0_18px_40px_-24px_rgba(27,42,74,0.30)]">
            <h3 className="mb-3 text-base font-serif font-semibold text-[#1B2A4A] dark:text-[#EDE6DC]">Quick Log</h3>
            <AddTransactionForm
              onSuccess={() => setRefresh(prev => prev + 1)}
              compact
              spendableBalance={spendableBalance}
            />
          </div>

          <RecentTransactions transactions={transactions.slice(0, 5)} reserved={reserved} />
        </div>
      </div>
    </div>
  );
};

export default Dashboard;
