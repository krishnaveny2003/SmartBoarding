import React from 'react';
import { Star } from 'lucide-react';

export const StarRating = ({
  rating = 0,
  maxRating = 5,
  onChange,
  size = 'w-4 h-4',
  interactive = false,
  showScore = true,
}) => {
  return (
    <div className="inline-flex items-center gap-1">
      {Array.from({ length: maxRating }).map((_, i) => {
        const starNumber = i + 1;
        const isFilled = starNumber <= Math.round(rating);

        return (
          <button
            key={i}
            type="button"
            disabled={!interactive}
            onClick={() => interactive && onChange && onChange(starNumber)}
            className={`${
              interactive ? 'cursor-pointer hover:scale-110 transition-transform' : 'cursor-default'
            } p-0.5 focus:outline-none`}
          >
            <Star
              className={`${size} ${
                isFilled
                  ? 'text-[#A55704] fill-[#A55704]'
                  : 'text-gray-300 stroke-gray-300'
              }`}
            />
          </button>
        );
      })}
      {showScore && rating > 0 && (
        <span className="text-xs font-bold text-[#09251C] ml-1">
          {Number(rating).toFixed(1)}
        </span>
      )}
    </div>
  );
};

export default StarRating;
