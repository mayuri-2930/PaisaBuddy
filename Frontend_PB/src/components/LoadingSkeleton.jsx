// src/components/LoadingSkeleton.jsx
import React from 'react';

const LoadingSkeleton = ({ type = 'card', count = 3 }) => {
  if (type === 'transaction') {
    return (
      <div className="space-y-3">
        {[...Array(count)].map((_, i) => (
          <div key={i} className="flex items-center gap-3 p-3 rounded-xl bg-violet-50 dark:bg-violet-950/20 animate-pulse">
            <div className="w-10 h-10 rounded-full bg-violet-100 dark:bg-violet-900/30"></div>
            <div className="flex-1">
              <div className="h-4 bg-violet-100 dark:bg-violet-900/30 rounded w-32 mb-2"></div>
              <div className="h-3 bg-violet-100 dark:bg-violet-900/30 rounded w-24"></div>
            </div>
            <div className="w-16 h-5 bg-violet-100 dark:bg-violet-900/30 rounded"></div>
          </div>
        ))}
      </div>
    );
  }
  return (
    <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
      {[...Array(count)].map((_, i) => (
        <div key={i} className="h-32 bg-violet-50 dark:bg-violet-950/20 rounded-2xl animate-pulse"></div>
      ))}
    </div>
  );
};

export default LoadingSkeleton;