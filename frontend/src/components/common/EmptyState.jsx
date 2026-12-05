import React from 'react';
import Button from './Button';
import { Home } from 'lucide-react';

export const EmptyState = ({
  icon: Icon = Home,
  title = 'No items found',
  description = 'Try adjusting your search filters or check back later.',
  actionLabel,
  onAction,
}) => {
  return (
    <div className="flex flex-col items-center justify-center text-center p-8 sm:p-12 bg-[#FFFDFC] rounded-2xl border border-[#E8D8C5] my-6">
      <div className="w-16 h-16 rounded-2xl bg-[#F3D2AF] flex items-center justify-center text-[#09251C] mb-4">
        <Icon className="w-8 h-8" />
      </div>
      <h3 className="text-lg font-bold text-[#09251C]">{title}</h3>
      <p className="text-sm text-[#647168] max-w-md mt-1 mb-6 leading-relaxed">
        {description}
      </p>
      {actionLabel && onAction && (
        <Button variant="primary" size="md" onClick={onAction}>
          {actionLabel}
        </Button>
      )}
    </div>
  );
};

export default EmptyState;
