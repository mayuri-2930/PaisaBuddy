// src/pages/Dashboard/RecentTransactions.jsx
import React from 'react';
import Card from '../../components/Card';
import TransactionCard from '../../components/TransactionCard';
import TransactionChart from '../Transactions/TransactionChart';
import { Receipt } from 'lucide-react';

function isCurrentMonth(dateStr) {
  if (!dateStr) return false;
  const d = new Date(dateStr);
  const now = new Date();
  return d.getFullYear() === now.getFullYear() && d.getMonth() === now.getMonth();
}

const RecentTransactions = ({ transactions, reserved = [] }) => {
  const currentMonthTxns = transactions.filter(t => isCurrentMonth(t.date));

  const paidReservedAsTxns = reserved
    .filter(r => r.status === 'PAID' && r.paidDate && isCurrentMonth(r.paidDate))
    .map(r => ({
      id: `reserved-${r.id}`,
      amount: r.amount,
      category: deriveCategoryFromTitle(r.title),
      description: '[Reserved] ' + r.title,
      date: r.paidDate,
      _isReserved: true,
    }));

  const allForChart = [...currentMonthTxns, ...paidReservedAsTxns];

  return (
    <Card hover>
      <div className="flex justify-between items-center mb-4">
        <div className="flex items-center gap-2">
          <span className="rounded-lg bg-[#EAEDF5] dark:bg-[#232A3D] p-1.5 text-[#1B2A4A] dark:text-[#A9B6D6]">
            <Receipt size={15} />
          </span>
          <h3 className="font-serif font-semibold text-[#1B2A4A] dark:text-[#EDE6DC]">Recent Ledger</h3>
        </div>
        <a
          href="/transactions"
          className="text-sm font-medium text-[#8B3A3A] dark:text-[#E8A23C] hover:underline transition-colors"
        >
          View all →
        </a>
      </div>

      {/* Chart — current month only */}
      <div className="mb-4">
        <p className="text-xs text-[#9C9486] dark:text-[#7E8499] mb-2">
          {new Date().toLocaleDateString('en-IN', { month: 'long', year: 'numeric' })}
        </p>
        <TransactionChart transactions={allForChart} />
      </div>

      {/* Recent transaction list */}
      <div className="space-y-2 mt-4">
        {transactions.length > 0
          ? transactions.map(txn => <TransactionCard key={txn.id} transaction={txn} />)
          : (
            <div className="py-8 text-center">
              <p className="text-[#9C9486] dark:text-[#7E8499]">
                No transactions yet. Add your first expense!
              </p>
            </div>
          )}
      </div>
    </Card>
  );
};

function deriveCategoryFromTitle(title) {
  if (!title) return 'Other';
  const t = title.toLowerCase();
  if (t.includes('rent') || t.includes('house') || t.includes('flat')) return 'Rent';
  if (t.includes('travel') || t.includes('pass') || t.includes('metro') || t.includes('bus')) return 'Travel';
  if (t.includes('laundry') || t.includes('wash')) return 'Laundry';
  if (t.includes('internet') || t.includes('broadband') || t.includes('wifi')) return 'Internet';
  if (t.includes('grocery') || t.includes('groceries')) return 'Groceries';
  if (t.includes('food') || t.includes('lunch') || t.includes('dinner') || t.includes('zomato') || t.includes('swiggy')) return 'Food';
  if (t.includes('emi') || t.includes('loan') || t.includes('mortgage')) return 'EMI';
  if (t.includes('electric') || t.includes('water') || t.includes('gas') || t.includes('bill')) return 'Utilities';
  if (t.includes('phone') || t.includes('mobile') || t.includes('recharge')) return 'Phone';
  if (t.includes('insurance')) return 'Insurance';
  if (t.includes('chore') || t.includes('maid') || t.includes('clean')) return 'Chores';
  return 'Other';
}

export default RecentTransactions;