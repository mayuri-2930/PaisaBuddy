// src/pages/Transactions/AddTransactionForm.jsx
import React, { useState } from 'react';
import { addTransaction } from '../../services/transactionService';
import { formatCurrency } from '../../utils/dateFormatter';
import { apiErrorMessage } from '../../utils/apiError';

const CATEGORIES = [
  'Food & Beverages',
  'Groceries',
  'Rent',
  'Travel & Fare',
  'Leisure',
  'Internet & Phone',
  'Bills & Utilities',
  'EMI & Loans',
  'Laundry & Chores',
  'Insurance',
  'Savings',
  'Other',
];

const today = () => new Date().toISOString().split('T')[0];

const inputBase =
  'rounded-xl border border-[#E6DDD0] bg-[#FCF9F3] px-3 py-2.5 text-sm text-[#1B2A4A] placeholder-[#CFC6B8] transition-all duration-200 focus:outline-none focus:ring-2 focus:ring-[#8B3A3A]/35 focus:border-[#8B3A3A] dark:border-[#2A3145] dark:bg-[#161B28] dark:text-[#EDE6DC] dark:placeholder-[#5C6378] dark:focus:ring-[#E8A23C]/30 dark:focus:border-[#E8A23C]';

/**
 * AddTransactionForm — single unified form used in both Dashboard (compact)
 * and TransactionPage (full). Logic identical; only layout/sizing differs.
 *
 * Props:
 *   onSuccess        – called after a successful save
 *   compact          – compact stacked layout for dashboard Quick Log
 *   spendableBalance – when provided, blocks saving if amount > spendableBalance
 */
const AddTransactionForm = ({ onSuccess, compact = false, spendableBalance }) => {
  const [form, setForm] = useState({
    amount: '',
    description: '',
    category: 'Food & Beverages',
    date: today(),
  });
  const [loading, setLoading] = useState(false);
  const [error, setError]     = useState('');

  const set = (key, val) => setForm(f => ({ ...f, [key]: val }));

  const hasSpendableCheck   = typeof spendableBalance === 'number';
  const isSpendableDepleted = hasSpendableCheck && spendableBalance <= 0;

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

      const amount = Number(form.amount);

    if (!form.amount || amount <= 0) {
      setError('Enter a valid amount.');
      return;
    }

    if (hasSpendableCheck) {
      if (spendableBalance <= 0) {
        setError('Your spendable balance is ₹0. You cannot log more expenses.');
        return;
      }
      if (amount > spendableBalance) {
        setError(
          `Amount exceeds your spendable balance of ${formatCurrency(spendableBalance)}.`
        );
        return;
      }
    }

    setLoading(true);
    try {
      await addTransaction({
        amount: form.amount,
        category: form.category,
        description: form.description || form.category,
        date: form.date,
      });
      setForm({ amount: '', description: '', category: 'Food & Beverages', date: today() });
      setError('');
      if (onSuccess) onSuccess();
    } catch (err) {
      setError(apiErrorMessage(err, 'Failed to add transaction. Please try again.'));
    } finally {
      setLoading(false);
    }
  };

  // ── Spendable depleted — shown in both modes ──────────────────────────
  if (isSpendableDepleted) {
    return (
      <div className="rounded-xl bg-[#FBEAE8] border border-[#F1C8C4] px-4 py-3 dark:bg-[#3A2422] dark:border-[#5A3835] animate-[shake_0.4s_ease-in-out]">
        <p className="text-sm font-semibold text-[#C0473F]">
          Spendable balance is ₹0
        </p>
        <p className="text-xs text-[#C0473F]/80 mt-0.5">
          All your income has been allocated to expenses, reserved costs, and savings goals.
          You cannot log additional transactions until your balance is replenished.
        </p>
        <style>{`
          @keyframes shake {
            0%, 100% { transform: translateX(0); }
            25% { transform: translateX(-3px); }
            75% { transform: translateX(3px); }
          }
        `}</style>
      </div>
    );
  }

  // ── Shared fields ─────────────────────────────────────────────────────
  const amountInput = (
    <div className="relative">
      <span className="absolute left-3 top-1/2 -translate-y-1/2 text-[#CFC6B8] dark:text-[#5C6378] text-sm">₹</span>
      <input
        type="number"
        placeholder="Amount"
        min="0.01"
        max={hasSpendableCheck ? spendableBalance : undefined}
        step="0.01"
        value={form.amount}
        onChange={e => set('amount', e.target.value)}
        className={`${inputBase} pl-7 pr-3 ${compact ? 'w-full' : 'w-32'}`}
      />
    </div>
  );

  const categorySelect = (
    <input
      list="expense-category-options"
      maxLength="100"
      placeholder="Category"
      value={form.category}
      onChange={e => set('category', e.target.value)}
      className={`${inputBase} ${compact ? 'w-full' : ''}`}
    />
  );

  const descriptionInput = (
    <input
      type="text"
      placeholder="Description (optional)"
      value={form.description}
      onChange={e => set('description', e.target.value)}
      className={`${inputBase} ${compact ? 'flex-1' : 'flex-1 min-w-[140px]'}`}
    />
  );

  const dateInput = (
    <input
      type="date"
      value={form.date}
      onChange={e => set('date', e.target.value)}
      className={inputBase}
    />
  );

  const submitButton = (
    <button
      type="submit"
      disabled={loading}
      className={`rounded-xl bg-gradient-to-r from-[#1B2A4A] to-[#8B3A3A] text-sm font-semibold text-white shadow-[0_8px_20px_-8px_rgba(27,42,74,0.5)] transition-all duration-200 hover:shadow-[0_10px_24px_-8px_rgba(139,58,58,0.6)] hover:-translate-y-0.5 disabled:opacity-60 disabled:translate-y-0 active:translate-y-0 ${
        compact ? 'w-full py-2.5' : 'px-5 py-2'
      }`}
    >
      {loading ? 'Saving…' : compact ? 'Log Transaction' : '+ Add'}
    </button>
  );

  // ── Compact layout (Dashboard Quick Log) ─────────────────────────────
  if (compact) {
    return (
      <form onSubmit={handleSubmit} className="space-y-3">
        <datalist id="expense-category-options">
          {CATEGORIES.map(c => <option key={c} value={c} />)}
        </datalist>
        {hasSpendableCheck && spendableBalance > 0 && (
          <p className="text-xs text-[#9C9486] dark:text-[#7E8499]">
            Available to spend:{' '}
            <span className="font-semibold text-[#3F8C5E] dark:text-[#6FCB94]">
              {formatCurrency(spendableBalance)}
            </span>
          </p>
        )}
        <div className="flex flex-col sm:flex-row gap-2">
          {amountInput}
          {categorySelect}
        </div>
        <div className="flex flex-col sm:flex-row gap-2">
          {descriptionInput}
          {dateInput}
        </div>
        {error && <p className="text-xs text-[#C0473F]">{error}</p>}
        {submitButton}
      </form>
    );
  }

  // ── Full layout (TransactionPage) ─────────────────────────────────────
  return (
    <form
      onSubmit={handleSubmit}
      className="flex flex-wrap items-end gap-3 rounded-xl border border-[#E6DDD0] bg-white/80 p-4 shadow-sm dark:border-[#2A3145] dark:bg-[#161B28]/80"
    >
      <datalist id="expense-category-options">
        {CATEGORIES.map(c => <option key={c} value={c} />)}
      </datalist>
      {hasSpendableCheck && spendableBalance > 0 && (
        <p className="w-full text-xs text-[#9C9486] dark:text-[#7E8499] -mb-1">
          Spendable:{' '}
          <span className="font-semibold text-[#3F8C5E] dark:text-[#6FCB94]">
            {formatCurrency(spendableBalance)}
          </span>
        </p>
      )}
      {amountInput}
      {categorySelect}
      {descriptionInput}
      {dateInput}
      {error && <p className="w-full text-xs text-[#C0473F]">{error}</p>}
      {submitButton}
    </form>
  );
};

export default AddTransactionForm;
