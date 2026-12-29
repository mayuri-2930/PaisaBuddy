// src/components/TransactionCard.jsx
import React from 'react';
import { categoryColors, getCategoryIcon } from '../utils/categoryColors';
import { formatCurrency } from '../utils/dateFormatter';
import { ArrowDownLeft, ArrowUpRight, Pencil, Trash2 } from 'lucide-react';

const formatDateTime = (createdAt, date) => {
  const raw = createdAt || date;
  if (!raw) return '—';
  const d = new Date(raw);
  if (isNaN(d.getTime())) return String(raw);
  const dateStr = d.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
  if (createdAt) {
    const timeStr = d.toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit', hour12: true });
    return `${dateStr} · ${timeStr}`;
  }
  return dateStr;
};

const TransactionCard = ({ transaction, onEdit, onDelete }) => {
  const isCredit   = transaction.type === 'CREDIT';
  const Icon       = getCategoryIcon(transaction.category);
  const color      = categoryColors[transaction.category] || categoryColors.Other;
  const isReserved = transaction.description?.startsWith('[Reserved]');

  return (
    <div className={`group flex items-center justify-between rounded-xl border p-3 transition-all duration-200 hover:-translate-y-0.5 hover:shadow-[0_8px_24px_-12px_rgba(27,42,74,0.20)] ${
      isCredit
        ? 'border-[#D9EBE0] bg-[#F2FBF6] dark:border-[#26352E] dark:bg-[#161F1A]'
        : 'border-[#EDE3D6] bg-[#FCF9F3] dark:border-[#2A3145] dark:bg-[#161B28]'
    }`}>
      <div className="flex items-center gap-3 min-w-0">
        {/* Icon */}
        <div className={`w-10 h-10 shrink-0 rounded-full flex items-center justify-center transition-transform duration-200 group-hover:scale-105 ${
          isCredit ? 'bg-[#DCF3E5] text-[#3F8C5E] dark:bg-[#26352E] dark:text-[#6FCB94]' : `${color.bg} ${color.text}`
        }`}>
          {isCredit ? <ArrowDownLeft size={18} /> : <Icon size={18} />}
        </div>

        {/* Details */}
        <div className="min-w-0">
          <p className="font-medium text-[#1B2A4A] dark:text-[#EDE6DC] truncate">
            {transaction.description}
            {isReserved && (
              <span className="ml-2 rounded-full bg-[#FCF1DC] px-1.5 py-0.5 text-xs text-[#A6731E] dark:bg-[#3A301C] dark:text-[#E8A23C]">
                reserved
              </span>
            )}
          </p>
          <p className="text-xs text-[#9C9486] dark:text-[#7E8499]">
            {formatDateTime(transaction.createdAt, transaction.date)}
          </p>
          <p className="text-xs text-[#9C9486] dark:text-[#7E8499]">{transaction.category}</p>
        </div>
      </div>

      {/* Amount */}
      <div className={`ml-3 shrink-0 font-serif font-semibold flex items-center gap-1 ${
        isCredit ? 'text-[#3F8C5E] dark:text-[#6FCB94]' : 'text-[#C0473F]'
      }`}>
        {isCredit ? <ArrowDownLeft size={14} /> : <ArrowUpRight size={14} />}
        {isCredit ? '+' : '-'}{formatCurrency(Math.abs(transaction.amount))}
      </div>
      {(onEdit || onDelete) && (
        <div className="ml-2 flex shrink-0 gap-1">
          {onEdit && <button type="button" aria-label="Edit transaction" title="Edit" onClick={onEdit}
            className="rounded-lg p-2 text-slate-500 hover:bg-white hover:text-slate-900 dark:hover:bg-slate-800 dark:hover:text-white"><Pencil size={15} /></button>}
          {onDelete && <button type="button" aria-label="Delete transaction" title="Delete" onClick={onDelete}
            className="rounded-lg p-2 text-rose-500 hover:bg-white dark:hover:bg-slate-800"><Trash2 size={15} /></button>}
        </div>
      )}
    </div>
  );
};

export default TransactionCard;
