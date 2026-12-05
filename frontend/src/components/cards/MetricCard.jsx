import React from 'react';

export const MetricCard = ({
  title,
  value,
  subtitle,
  icon: Icon,
  trend,
  trendPositive = true,
  color = 'green',
}) => {
  const colorMap = {
    green: 'bg-[#F3D2AF] text-[#09251C]',
    gold: 'bg-[#F8EADC] text-[#A55704]',
    blue: 'bg-blue-50 text-blue-700',
    purple: 'bg-purple-50 text-purple-700',
    rose: 'bg-rose-50 text-rose-700',
  };

  return (
    <div className="sb-metric-card bg-[#FFFDFC] rounded-2xl p-5 border border-[#E8D8C5] shadow-[0_8px_24px_rgba(9,37,28,.07)] hover:-translate-y-0.5 hover:shadow-[0_14px_32px_rgba(9,37,28,.11)] transition-all flex items-start justify-between">
      <div>
        <p className="text-xs font-semibold text-[#647168] uppercase tracking-wider">{title}</p>
        <h3 className="text-2xl font-extrabold text-[#09251C] mt-1.5">{value}</h3>
        {subtitle && <p className="text-xs text-[#647168] mt-1">{subtitle}</p>}
        {trend && (
          <div className="flex items-center gap-1 text-xs mt-2">
            <span
              className={`font-bold ${
                trendPositive ? 'text-emerald-600' : 'text-rose-600'
              }`}
            >
              {trendPositive ? '↑' : '↓'} {trend}
            </span>
            <span className="text-[#647168]">vs last month</span>
          </div>
        )}
      </div>

      {Icon && (
        <div className={`p-3 rounded-2xl ${colorMap[color] || colorMap.green} shrink-0`}>
          <Icon className="w-5 h-5" />
        </div>
      )}
    </div>
  );
};

export default MetricCard;
