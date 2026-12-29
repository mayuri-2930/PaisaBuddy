import React, { useState } from 'react';
import { Check, X } from 'lucide-react';
import TransactionCard from '../../components/TransactionCard';
import { updateTransaction, deleteTransaction } from '../../services/transactionService';
import { apiErrorMessage } from '../../utils/apiError';

const editable = (transaction) => !transaction.description?.startsWith('[Reserved]')
  && !(transaction.type === 'CREDIT' && transaction.category?.toLowerCase() === 'salary');

export default function TransactionList({ transactions, onChanged }) {
  const [editing, setEditing] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const startEdit = (transaction) => {
    setError('');
    setEditing({ ...transaction, amount: String(transaction.amount) });
  };

  const save = async (event) => {
    event.preventDefault();
    if (!editing || Number(editing.amount) <= 0) {
      setError('Enter a positive amount.');
      return;
    }
    setBusy(true);
    try {
      await updateTransaction(editing.id, {
        amount: editing.amount,
        category: editing.category.trim(),
        description: editing.description.trim(),
        date: editing.date,
      });
      setEditing(null);
      await onChanged?.();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, 'Could not update this transaction.'));
    } finally {
      setBusy(false);
    }
  };

  const remove = async (transaction) => {
    if (!window.confirm(`Delete “${transaction.description}” from your history?`)) return;
    setError('');
    setBusy(true);
    try {
      await deleteTransaction(transaction.id);
      await onChanged?.();
    } catch (requestError) {
      setError(apiErrorMessage(requestError, 'Could not delete this transaction.'));
    } finally {
      setBusy(false);
    }
  };

  if (transactions.length === 0) {
    return <div className="py-12 text-center text-gray-400">No transactions match these filters.</div>;
  }

  return (
    <div className="space-y-2 max-h-[70vh] overflow-y-auto pr-1">
      {error && <p role="alert" className="rounded-lg bg-rose-50 px-3 py-2 text-sm text-rose-700 dark:bg-rose-950/30 dark:text-rose-200">{error}</p>}
      {transactions.map(transaction => (
        <div key={transaction.id}>
          <TransactionCard transaction={transaction}
            onEdit={editable(transaction) ? () => startEdit(transaction) : undefined}
            onDelete={editable(transaction) ? () => remove(transaction) : undefined} />
          {editing?.id === transaction.id && (
            <form onSubmit={save} className="mt-2 grid grid-cols-1 gap-2 rounded-xl border border-slate-200 bg-slate-50 p-3 sm:grid-cols-2 dark:border-slate-700 dark:bg-slate-900/60">
              <input required min="0.01" step="0.01" type="number" value={editing.amount}
                onChange={event => setEditing(current => ({ ...current, amount: event.target.value }))}
                aria-label="Amount" className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-900 dark:text-white" />
              <input required maxLength="100" value={editing.category}
                onChange={event => setEditing(current => ({ ...current, category: event.target.value }))}
                aria-label="Category" className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-900 dark:text-white" />
              <input required maxLength="255" value={editing.description}
                onChange={event => setEditing(current => ({ ...current, description: event.target.value }))}
                aria-label="Description" className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-900 dark:text-white" />
              <input required type="date" value={editing.date}
                onChange={event => setEditing(current => ({ ...current, date: event.target.value }))}
                aria-label="Date" className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm dark:border-slate-700 dark:bg-slate-900 dark:text-white" />
              <div className="flex gap-2 sm:col-span-2 sm:justify-end">
                <button type="button" disabled={busy} onClick={() => setEditing(null)} className="inline-flex items-center gap-1 rounded-lg border border-slate-300 px-3 py-2 text-sm dark:border-slate-600"><X size={14} /> Cancel</button>
                <button disabled={busy} className="inline-flex items-center gap-1 rounded-lg bg-slate-900 px-3 py-2 text-sm text-white disabled:opacity-60 dark:bg-teal-600"><Check size={14} /> {busy ? 'Saving…' : 'Save changes'}</button>
              </div>
            </form>
          )}
        </div>
      ))}
    </div>
  );
}
