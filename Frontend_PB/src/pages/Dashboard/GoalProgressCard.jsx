// src/pages/Dashboard/GoalProgressCard.jsx
import React from 'react';
import { useNavigate } from 'react-router-dom';
import { formatCurrency } from '../../utils/dateFormatter';
import { ChevronRight, Target } from 'lucide-react';

const GoalProgressCard = ({ goals, totalSavedAcrossGoals }) => {
  const navigate = useNavigate();
  const topGoals  = goals.slice(0, 3);
  const topGoal   = topGoals[0];

  return (
    <div className="space-y-3">
      {/* Primary goal — sky blue pastel container */}
      <div
        className="group relative overflow-hidden rounded-2xl bg-skyhue-50 dark:bg-[#141C2B] border border-skyhue-200 dark:border-navy-800/30 p-5 shadow-sm cursor-pointer transition-all duration-300 hover:-translate-y-1 hover:shadow-card-md"
        onClick={() => navigate('/transactions')}
        title="Go to Savings Goals"
      >
        <div className="absolute -right-10 -top-10 h-24 w-24 rounded-full bg-navy-700/5 transition-transform duration-500 group-hover:scale-125" />

        {topGoal ? (
          <div className="relative z-10">
            <div className="flex items-center justify-between mb-2">
              <div className="flex items-center gap-2">
                <span className="rounded-lg bg-skyhue-200 dark:bg-navy-900/30 p-1.5 text-navy-700 dark:text-skyhue-200">
                  <Target size={14} />
                </span>
                <p className="font-semibold text-navy-700 dark:text-skyhue-100">{topGoal.title}</p>
              </div>
              <div className="flex items-center gap-1">
                <span className="text-sm pb-balance font-bold text-garnet-600 dark:text-peach-200">
                  {Math.round(topGoal.progressPercent || 0)}%
                </span>
                <ChevronRight size={14} className="text-skyhue-200 transition-transform duration-300 group-hover:translate-x-1" />
              </div>
            </div>

            <div className="h-2.5 rounded-full bg-skyhue-200/60 dark:bg-navy-900/30 mb-3 overflow-hidden">
              <div
                className="h-full rounded-full bg-gradient-to-r from-navy-700 via-garnet-600 to-umber-500 transition-all duration-700 ease-out"
                style={{ width: `${Math.min(topGoal.progressPercent || 0, 100)}%` }}
              />
            </div>

            <div className="flex items-center justify-between text-xs text-umber-500 dark:text-skyhue-200/50">
              <span>Target: {formatCurrency(topGoal.targetAmount || 0)}</span>
              <span className="font-medium text-forest-700 dark:text-forest-600">Saved: {formatCurrency(topGoal.totalSaved || 0)}</span>
            </div>

            <p className="mt-3 text-xs text-garnet-600 dark:text-peach-200 flex items-center gap-1 font-medium">
              <ChevronRight size={11} /> Tap to manage savings goals
            </p>
          </div>
        ) : (
          <div className="relative z-10 text-center py-2">
            <div className="mx-auto mb-2 flex h-10 w-10 items-center justify-center rounded-full bg-skyhue-200 dark:bg-navy-900/30 text-navy-700 dark:text-skyhue-200">
              <Target size={18} />
            </div>
            <p className="text-sm text-umber-500 dark:text-skyhue-200/50 mb-2">No goals created yet.</p>
            <p className="text-xs text-garnet-600 dark:text-peach-200 flex items-center justify-center gap-1 font-medium">
              <ChevronRight size={11} /> Tap to create a savings goal
            </p>
          </div>
        )}
      </div>

      {/* Secondary goals — violet pastel container */}
      {topGoals.slice(1).map(goal => (
        <div
          key={goal.id}
          className="group rounded-2xl bg-violet-50 dark:bg-[#1D1730] border border-violet-200 dark:border-violet-900/30 p-4 shadow-sm cursor-pointer transition-all duration-300 hover:-translate-y-0.5 hover:shadow-card-md"
          onClick={() => navigate('/transactions')}
        >
          <div className="flex items-center justify-between mb-1.5">
            <p className="text-sm font-medium text-navy-700 dark:text-violet-100">{goal.title}</p>
            <span className="text-xs font-semibold text-garnet-600 dark:text-peach-200">{Math.round(goal.progressPercent || 0)}%</span>
          </div>
          <div className="h-1.5 rounded-full bg-violet-200/60 dark:bg-violet-900/30 overflow-hidden">
            <div
              className="h-full rounded-full bg-gradient-to-r from-navy-700 to-garnet-600 transition-all duration-700 ease-out"
              style={{ width: `${Math.min(goal.progressPercent || 0, 100)}%` }}
            />
          </div>
        </div>
      ))}
    </div>
  );
};

export default GoalProgressCard;