import React from 'react';
import Card from '../../components/Card';
import TransactionCard from '../../components/TransactionCard';
import { Receipt } from 'lucide-react';

const RecentTransactions = ({ transactions = [] }) => (
  <Card hover>
    <div className="mb-4 flex items-center justify-between">
      <div className="flex items-center gap-2">
        <span className="rounded-lg bg-[#EAEDF5] p-1.5 text-[#1B2A4A] dark:bg-[#232A3D] dark:text-[#A9B6D6]"><Receipt size={15} /></span>
        <h3 className="font-serif font-semibold text-[#1B2A4A] dark:text-[#EDE6DC]">Recent transactions</h3>
      </div>
      <a href="/transactions" className="text-sm font-medium text-[#8B3A3A] hover:underline dark:text-[#E8A23C]">View all →</a>
    </div>
    <div className="space-y-2">
      {transactions.length ? transactions.map(txn => <TransactionCard key={txn.id} transaction={txn} />)
        : <p className="py-8 text-center text-sm text-slate-500">No transactions recorded yet.</p>}
    </div>
  </Card>
);

export default RecentTransactions;
