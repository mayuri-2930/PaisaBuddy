// src/pages/Dashboard/DashboardHeader.jsx
import React from 'react';

const getGreeting = () => {
  const hour = new Date().getHours();
  if (hour < 12) return 'Good morning';
  if (hour < 17) return 'Good afternoon';
  return 'Good evening';
};

const DashboardHeader = ({ userName }) => {
  return (
    <div className="flex items-start justify-between gap-4 animate-[fadeIn_0.5s_ease-out]">
      <div>
        <p className="text-xs font-semibold uppercase tracking-[0.2em] text-[#8B3A3A] dark:text-[#E8A23C]">
          {getGreeting()}
        </p>
        <h1 className="mt-1 text-3xl sm:text-4xl font-serif font-bold text-[#1B2A4A] dark:text-[#EDE6DC] tracking-tight">
          {userName || 'User'} <span className="inline-block animate-[wave_2.2s_ease-in-out_infinite]">👋</span>
        </h1>
        <p className="mt-1.5 text-sm text-[#7C7567] dark:text-[#9B9488]">
          Here's where your money stands today.
        </p>
      </div>

      {/* Decorative bazaar dot — small signature flourish */}
      <div className="hidden sm:flex items-center gap-1.5 mt-2 shrink-0">
        <span className="h-2 w-2 rounded-full bg-[#1B2A4A]" />
        <span className="h-2 w-2 rounded-full bg-[#8B3A3A]" />
        <span className="h-2 w-2 rounded-full bg-[#E8A23C]" />
      </div>

      <style>{`
        @keyframes fadeIn {
          from { opacity: 0; transform: translateY(-6px); }
          to   { opacity: 1; transform: translateY(0); }
        }
        @keyframes wave {
          0%, 60%, 100% { transform: rotate(0deg); }
          10%, 30% { transform: rotate(14deg); }
          20% { transform: rotate(-8deg); }
          40% { transform: rotate(10deg); }
          50% { transform: rotate(0deg); }
        }
      `}</style>
    </div>
  );
};

export default DashboardHeader;