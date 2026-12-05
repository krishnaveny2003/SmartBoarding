import React from 'react';
import Badge from '../common/Badge';
import { Calendar, User, ArrowRight } from 'lucide-react';

export const BookingCard = ({ booking, role = 'student', onViewDetails }) => {
  return (
    <div className="bg-[#FFFDFC] rounded-2xl border border-[#E8D8C5] p-5 shadow-[0_8px_24px_rgba(9,37,28,.06)] hover:-translate-y-0.5 hover:border-[#09251C]/25 hover:shadow-[0_16px_36px_rgba(9,37,28,.10)] transition-all flex flex-col justify-between">
      <div>
        <div className="flex items-center justify-between gap-2 mb-3">
          <span className="text-xs font-mono font-bold text-[#647168]">
            #{booking.id}
          </span>
          <Badge status={booking.status} />
        </div>

        <h4 className="text-base font-bold text-[#09251C] leading-snug line-clamp-1">
          {booking.propertyName}
        </h4>

        <div className="mt-3 space-y-1.5 text-xs text-[#647168]">
          <div className="flex items-center gap-2">
            <span className="font-semibold text-[#09251C]">{booking.roomNumber}</span>
            <span>({booking.roomType})</span>
            {booking.bedNumber && <span>• Bed {booking.bedNumber}</span>}
          </div>

          <div className="flex items-center gap-2">
            <Calendar className="w-3.5 h-3.5 text-[#A55704]" />
            <span>Move-in: <strong>{booking.moveInDate}</strong></span>
            <span>•</span>
            <span>Duration: {booking.stayDurationMonths} mos</span>
          </div>

          {role === 'student' ? (
            <div className="flex items-center gap-2">
              <User className="w-3.5 h-3.5 text-[#09251C]" />
              <span>Owner: {booking.ownerName}</span>
              <span className="text-[11px] text-[#647168]">({booking.ownerPhone})</span>
            </div>
          ) : (
            <div className="flex items-center gap-2">
              <User className="w-3.5 h-3.5 text-[#09251C]" />
              <span>Student: <strong>{booking.studentName}</strong></span>
              <span className="text-[11px] text-[#647168]">({booking.studentUniversity})</span>
            </div>
          )}
        </div>
      </div>

      <div className="flex items-center justify-between pt-4 mt-4 border-t border-[#E8D8C5]">
        <div>
          <span className="text-xs text-[#647168]">Rent: </span>
          <span className="text-sm font-extrabold text-[#09251C]">
            Rs. {Number(booking.monthlyRent).toLocaleString()}
          </span>
          <span className="text-[10px] text-[#647168]">/mo</span>
        </div>

        <div className="flex items-center gap-2">
          {onViewDetails && (
            <button
              type="button"
              onClick={() => onViewDetails(booking)}
              className="text-xs text-[#09251C] hover:underline font-semibold flex items-center gap-1"
            >
              Details <ArrowRight className="w-3 h-3" />
            </button>
          )}
        </div>
      </div>
    </div>
  );
};

export default BookingCard;
