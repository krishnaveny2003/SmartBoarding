import React from 'react';

export const PropertyCardSkeleton = () => (
  <div className="bg-white rounded-2xl border border-[#E8D8C5] overflow-hidden animate-pulse">
    <div className="h-48 bg-[#F3D2AF]/60" />
    <div className="p-4 space-y-3">
      <div className="h-4 bg-gray-200 rounded-md w-3/4" />
      <div className="h-3 bg-gray-200 rounded-md w-1/2" />
      <div className="flex gap-2 pt-2">
        <div className="h-6 bg-gray-200 rounded-full w-16" />
        <div className="h-6 bg-gray-200 rounded-full w-20" />
      </div>
      <div className="pt-3 border-t border-gray-100 flex justify-between items-center">
        <div className="h-5 bg-gray-200 rounded-md w-24" />
        <div className="h-8 bg-gray-200 rounded-xl w-24" />
      </div>
    </div>
  </div>
);

export const TableSkeleton = ({ rows = 5, cols = 5 }) => (
  <div className="w-full bg-white rounded-2xl border border-[#E8D8C5] overflow-hidden animate-pulse">
    <div className="h-12 bg-gray-100 border-b border-gray-200" />
    {Array.from({ length: rows }).map((_, r) => (
      <div key={r} className="flex gap-4 p-4 border-b border-gray-100 items-center">
        {Array.from({ length: cols }).map((_, c) => (
          <div key={c} className="h-4 bg-gray-200 rounded-md flex-1" />
        ))}
      </div>
    ))}
  </div>
);

export default PropertyCardSkeleton;
