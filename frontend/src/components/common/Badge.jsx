import React from 'react';

export const Badge = ({ status, variant, children, className = '' }) => {
  const text = children || status;

  // Derive styling based on status string or explicit variant
  let styleClasses = 'bg-[#F8EADC] text-[#09251C] border-[#E8D8C5]';

  const normalized = (variant || status || '').toLowerCase();

  if (
    normalized.includes('approved') ||
    normalized.includes('confirmed') ||
    normalized.includes('active') ||
    normalized.includes('paid') ||
    normalized.includes('completed') ||
    normalized.includes('resolved')
  ) {
    styleClasses = 'bg-emerald-50 text-emerald-800 border-emerald-200/80';
  } else if (
    normalized.includes('pending') ||
    normalized.includes('requested') ||
    normalized.includes('under')
  ) {
    styleClasses = 'bg-[#F3D2AF] text-[#824304] border-[#A55704]/30';
  } else if (
    normalized.includes('rejected') ||
    normalized.includes('cancelled') ||
    normalized.includes('suspended') ||
    normalized.includes('failed') ||
    normalized.includes('danger')
  ) {
    styleClasses = 'bg-rose-50 text-rose-800 border-rose-200/80';
  } else if (
    normalized.includes('correction') ||
    normalized.includes('accepted') ||
    normalized.includes('draft') ||
    normalized.includes('info')
  ) {
    styleClasses = 'bg-[#F8EADC] text-[#09251C] border-[#A55704]/25';
  } else if (normalized.includes('expired')) {
    styleClasses = 'bg-zinc-100 text-zinc-600 border-zinc-200';
  }

  return (
    <span
      className={`inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold border ${styleClasses} ${className}`}
    >
      <span className="w-1.5 h-1.5 rounded-full bg-current opacity-70"></span>
      {text}
    </span>
  );
};

export default Badge;
