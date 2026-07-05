// src/pages/Dashboard/SummaryCards.jsx
import React from 'react';
import { formatCurrency } from '../../utils/dateFormatter';
import { Wallet, CreditCard, Lock } from 'lucide-react';

const SummaryCards = ({
  totalSpent,
  totalReserved,
  totalGoalSavings,
  spendableBalance,
}) => {
  return (
    <div className="grid grid-cols-1 md:grid-cols-3 gap-4">

      {/* Spendable Balance — hero card */}
      <div className="md:col-span-1 relative overflow-hidden rounded-2xl bg-gradient-to-br from-[#1B2A4A] via-[#8B3A3A] to-[#E8A23C] p-6 text-white shadow-[0_20px_50px_-20px_rgba(27,42,74,0.55)] transition-transform duration-300 hover:-translate-y-1 shimmer">
        <div className="relative z-10">
          <div className="flex items-center gap-2">
            <span className="rounded-lg bg-white/15 p-1.5">
              <Wallet size={15} />
            </span>
            <p className="text-xs font-semibold uppercase tracking-[0.18em] text-white/85">
              Spendable Balance
            </p>
          </div>
          <p className="mt-4 text-4xl font-serif font-bold tracking-tight">
            {formatCurrency(spendableBalance || 0)}
          </p>
          <p className="mt-3 flex items-center gap-1.5 text-xs text-white/75">
            <CreditCard size={13} />
            After reserved &amp; goal deductions
          </p>
        </div>
        {/* Decorative ring */}
        <div className="absolute -right-8 -bottom-8 h-32 w-32 rounded-full border-[3px] border-white/15" />
        <div className="absolute -right-2 -bottom-16 h-32 w-32 rounded-full border-[3px] border-white/10" />
      </div>

      {/* Total Spent */}
      <div className="group rounded-2xl bg-white dark:bg-[#161B28] border border-[#E6DDD0] dark:border-[#2A3145] p-6 shadow-sm transition-all duration-300 hover:-translate-y-1 hover:shadow-[0_18px_40px_-22px_rgba(192,71,63,0.35)]">
        <div className="flex items-start justify-between">
          <p className="text-xs font-semibold uppercase tracking-[0.18em] text-[#9C9486] dark:text-[#7E8499]">
            Total Spent
          </p>
          <span className="rounded-lg bg-[#FBEAE8] dark:bg-[#3A2422] p-1.5 text-[#C0473F] transition-transform duration-300 group-hover:scale-110 group-hover:rotate-3">
            <CreditCard size={16} />
          </span>
        </div>
        <p className="mt-4 text-3xl font-serif font-bold text-[#1B2A4A] dark:text-[#EDE6DC]">
          {formatCurrency(totalSpent || 0)}
        </p>
        <p className="mt-1 text-xs text-[#9C9486] dark:text-[#7E8499]">Includes paid reserved expenses</p>
      </div>

      {/* Reserved This Month */}
      <div className="group rounded-2xl bg-white dark:bg-[#161B28] border border-[#E6DDD0] dark:border-[#2A3145] p-6 shadow-sm transition-all duration-300 hover:-translate-y-1 hover:shadow-[0_18px_40px_-22px_rgba(232,162,60,0.4)]">
        <div className="flex items-start justify-between">
          <p className="text-xs font-semibold uppercase tracking-[0.18em] text-[#9C9486] dark:text-[#7E8499]">
            Reserved (This Month)
          </p>
          <span className="rounded-lg bg-[#FCF1DC] dark:bg-[#3A301C] p-1.5 text-[#E8A23C] transition-transform duration-300 group-hover:scale-110 group-hover:rotate-3">
            <Lock size={16} />
          </span>
        </div>
        <p className="mt-4 text-3xl font-serif font-bold text-[#1B2A4A] dark:text-[#EDE6DC]">
          {formatCurrency(totalReserved || 0)}
        </p>
        <p className="mt-1 text-xs text-[#9C9486] dark:text-[#7E8499]">
          Locked for current month's bills
        </p>
      </div>

    </div>
  );
};

export default SummaryCards;