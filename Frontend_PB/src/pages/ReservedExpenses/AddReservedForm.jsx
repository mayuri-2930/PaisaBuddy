// src/pages/ReservedExpenses/AddReservedForm.jsx
import React, { useState } from 'react';
import { addReserved, checkReservedFit } from '../../services/reservedService';
import { PlusCircle, X, AlertTriangle, CalendarClock } from 'lucide-react';
import { apiErrorMessage } from '../../utils/apiError';

const FREQUENCY_OPTIONS = [
  { value: 'ONE_TIME',  label: 'One Time' },
  { value: 'MONTHLY',   label: 'Monthly' },
  { value: 'QUARTERLY', label: 'Quarterly' },
  { value: 'YEARLY',    label: 'Yearly' },
];

const AddReservedForm = ({ onSuccess }) => {
  const [open, setOpen]       = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError]     = useState('');

  const [title, setTitle]             = useState('');
  const [amount, setAmount]           = useState('');
  const [frequency, setFrequency]     = useState('ONE_TIME');
  const [paymentDate, setPaymentDate] = useState('');
  const [startDate, setStartDate]     = useState('');
  const [endDate, setEndDate]         = useState('');

  // Insufficient-balance confirm prompt state
  const [showPrompt, setShowPrompt] = useState(false);
  const [pendingPayload, setPendingPayload] = useState(null);

  const isRecurring = frequency !== 'ONE_TIME';

  const reset = () => {
    setTitle(''); setAmount(''); setFrequency('ONE_TIME');
    setPaymentDate(''); setStartDate(''); setEndDate('');
    setError(''); setShowPrompt(false); setPendingPayload(null);
  };

  const buildPayload = () => ({
    title: title.trim(),
    amount: parseFloat(amount),
    frequency,
    paymentDate: paymentDate || null,
    dueDate: frequency === 'ONE_TIME' ? (paymentDate || null) : null,
    startDate: isRecurring ? startDate : null,
    endDate: isRecurring ? (endDate || null) : null,
  });

  const submitReserved = async (payload, deferToNextMonth) => {
    setLoading(true);
    try {
      await addReserved(payload, deferToNextMonth);
      reset();
      setOpen(false);
      if (onSuccess) onSuccess();
    } catch (err) {
      setError(apiErrorMessage(err, 'Failed to add reserved expense.'));
    } finally {
      setLoading(false);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    if (!title.trim()) return setError('Title is required.');
    if (!amount || isNaN(amount) || parseFloat(amount) <= 0) return setError('Enter a valid amount.');
    if (isRecurring && !startDate) return setError('Start date is required for recurring expenses.');

    const payload = buildPayload();

    setLoading(true);
    try {
      const { fits } = await checkReservedFit(payload);
      setLoading(false);

      if (!fits) {
        // Show confirm prompt instead of failing
        setPendingPayload(payload);
        setShowPrompt(true);
        return;
      }

      // Fits fine — proceed normally
      await submitReserved(payload, false);
    } catch (err) {
      setLoading(false);
      setError(apiErrorMessage(err, 'Could not verify balance. Please try again.'));
    }
  };

  const handlePromptChoice = async (deferToNextMonth) => {
    setShowPrompt(false);
    if (pendingPayload) await submitReserved(pendingPayload, deferToNextMonth);
  };

  return (
    <div>
      <button
        onClick={() => { setOpen(v => !v); reset(); }}
        disabled={loading}
        className="pb-btn-primary flex items-center gap-2"
      >
        {open ? <X size={16} /> : <PlusCircle size={16} />}
        {open ? 'Cancel' : '+ Add Reserved'}
      </button>

      {open && (
        <div className="mt-4 rounded-2xl border border-violet-100 bg-white p-6 shadow-card-md dark:border-violet-900/30 dark:bg-[#161229]">
          <h3 className="mb-4 text-base font-semibold text-navy-700 dark:text-lavender-100">
            New Reserved Expense
          </h3>

          <form onSubmit={handleSubmit} className="space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label className="pb-label mb-1 block">Title</label>
                <input
                  type="text" placeholder="e.g., Rent, Netflix, Insurance"
                  value={title} onChange={e => setTitle(e.target.value)}
                  className="pb-input"
                />
              </div>
              <div>
                <label className="pb-label mb-1 block">Amount (₹)</label>
                <input
                  type="number" placeholder="0.00" min="0" step="0.01"
                  value={amount} onChange={e => setAmount(e.target.value)}
                  className="pb-input"
                />
              </div>
            </div>

            <div>
              <label className="pb-label mb-1 block">Frequency</label>
              <div className="flex flex-wrap gap-2">
                {FREQUENCY_OPTIONS.map(opt => (
                  <button
                    key={opt.value} type="button"
                    onClick={() => setFrequency(opt.value)}
                    className={`rounded-xl px-4 py-1.5 text-sm font-medium transition border ${
                      frequency === opt.value
                        ? 'bg-navy-700 text-white border-navy-700'
                        : 'bg-white text-navy-600 border-violet-200 hover:border-navy-300 dark:bg-[#1D1730] dark:text-violet-200 dark:border-violet-900/40'
                    }`}
                  >
                    {opt.label}
                  </button>
                ))}
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label className="pb-label mb-1 block">
                  {isRecurring ? 'Preferred Payment Day (anchor date)' : 'Date of Payment'}
                </label>
                <input type="date" value={paymentDate} onChange={e => setPaymentDate(e.target.value)} className="pb-input" />
              </div>
              {isRecurring && (
                <div>
                  <label className="pb-label mb-1 block">Start Date <span className="text-garnet-500">*</span></label>
                  <input type="date" value={startDate} onChange={e => setStartDate(e.target.value)} className="pb-input" />
                </div>
              )}
            </div>

            {isRecurring && (
              <div className="sm:w-1/2">
                <label className="pb-label mb-1 block">End Date <span className="text-umber-400">(optional)</span></label>
                <input type="date" value={endDate} onChange={e => setEndDate(e.target.value)} className="pb-input" />
              </div>
            )}

            {error && <p className="text-sm text-garnet-500">{error}</p>}

            <div className="flex justify-end">
              <button type="submit" disabled={loading} className="pb-btn-primary">
                {loading ? 'Checking…' : 'Save Reserved Expense'}
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Insufficient balance confirm prompt */}
      {showPrompt && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 backdrop-blur-sm p-4">
          <div className="w-full max-w-md rounded-2xl border border-peach-200 bg-white p-6 shadow-card-lg dark:border-umber-800/30 dark:bg-[#161229] animate-fade-up">
            <div className="flex items-center gap-2 mb-3">
              <span className="rounded-full bg-peach-100 p-2 text-umber-600 dark:bg-umber-900/30 dark:text-peach-200">
                <AlertTriangle size={18} />
              </span>
              <h3 className="font-semibold text-navy-700 dark:text-lavender-100">Not enough spendable balance</h3>
            </div>
            <p className="text-sm text-umber-600 dark:text-violet-200/70 mb-5">
              Your current month's spendable balance can't cover this reserved expense.
              Would you like to start it this month anyway, or shift it to start next month —
              it'll be auto-deducted the moment next month's salary lands?
            </p>
            <div className="flex flex-col gap-2">
              <button
                onClick={() => handlePromptChoice(false)}
                disabled={loading}
                className="pb-btn-primary w-full"
              >
                Start this month anyway
              </button>
              <button
                onClick={() => handlePromptChoice(true)}
                disabled={loading}
                className="flex w-full items-center justify-center gap-2 rounded-xl border border-violet-200 bg-violet-50 px-5 py-2.5 text-sm font-semibold text-navy-700 transition hover:bg-violet-100 dark:border-violet-900/40 dark:bg-violet-950/20 dark:text-violet-200"
              >
                <CalendarClock size={15} /> Shift to next month
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default AddReservedForm;
