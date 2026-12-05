import React from 'react';

export const BrandWordmark = ({ className = '', onDark = false }) => (
  <span
    aria-label="StayHuB"
    className={`inline-flex items-baseline whitespace-nowrap font-heading font-bold leading-none tracking-[-0.04em] ${
      onDark ? 'rounded-md bg-[#F8EADC] px-1.5 py-1' : ''
    } ${className}`}
  >
    <span className="text-[#09251C]">Stay</span>
    <span className="text-[#A55704]">HuB</span>
  </span>
);

export default BrandWordmark;
