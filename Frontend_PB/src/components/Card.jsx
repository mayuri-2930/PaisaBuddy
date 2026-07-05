// src/components/Card.jsx
import React from 'react';

// tint: which pastel container background to use (consistent per purpose)
const TINTS = {
  default:  'bg-white dark:bg-[#161229]',
  lavender: 'bg-lavender-50 dark:bg-[#1B1733]',
  blush:    'bg-blush-50 dark:bg-[#241726]',
  peach:    'bg-peach-50 dark:bg-[#241C16]',
  sky:      'bg-skyhue-50 dark:bg-[#141C2B]',
  violet:   'bg-violet-50 dark:bg-[#1D1730]',
};

const Card = ({ children, className = '', hover = false, tint = 'default' }) => (
  <div className={`
    rounded-2xl border border-violet-100 p-5 shadow-card
    transition-all duration-200
    dark:border-violet-900/30
    ${TINTS[tint] || TINTS.default}
    ${hover ? 'hover:-translate-y-0.5 hover:shadow-card-md cursor-pointer' : ''}
    ${className}
  `}>
    {children}
  </div>
);

export default Card;