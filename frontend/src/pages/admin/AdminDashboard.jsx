import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import adminService from '../../services/adminService';
import MetricCard from '../../components/cards/MetricCard';
import Badge from '../../components/common/Badge';
import Button from '../../components/common/Button';
import {
  Users,
  Building,
  ShieldCheck,
  CalendarCheck,
  Clock,
  AlertTriangle,
  ArrowRight,
  TrendingUp,
  FileCheck,
  Activity,
  RotateCcw,
} from 'lucide-react';

export const AdminDashboard = () => {
  const navigate = useNavigate();
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [hoveredTrendIndex, setHoveredTrendIndex] = useState(null);
  const [hoveredPieIndex, setHoveredPieIndex] = useState(null);

  const loadMetrics = async () => {
    setLoading(true);
    setError(null);
    try {
      const metrics = await adminService.getDashboardMetrics();
      setData(metrics);
    } catch (err) {
      console.error('Failed to load admin metrics:', err);
      setError(err?.message || 'Could not load administrative data.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadMetrics();
  }, []);

  if (loading) {
    return (
      <div className="py-24 text-center space-y-3">
        <div className="w-8 h-8 border-3 border-[#09251C] border-t-transparent rounded-full animate-spin mx-auto" />
        <div className="text-xs text-[#647168]">
          Loading administrative metrics & analytics...
        </div>
      </div>
    );
  }

  if (error || !data) {
    return (
      <div className="py-16 text-center max-w-md mx-auto space-y-4">
        <div className="w-12 h-12 rounded-2xl bg-rose-50 text-rose-600 flex items-center justify-center mx-auto">
          <AlertTriangle className="w-6 h-6" />
        </div>
        <h3 className="text-base font-bold text-[#09251C]">Failed to Load Metrics</h3>
        <p className="text-xs text-[#647168]">{error || 'Unable to retrieve dashboard data.'}</p>
        <Button variant="primary" size="sm" icon={RotateCcw} onClick={loadMetrics}>
          Retry Loading
        </Button>
      </div>
    );
  }

  const kpis = data.kpis || {
    totalStudents: 0,
    totalOwners: 0,
    totalProperties: 0,
    verifiedProperties: 0,
    pendingVerifications: 0,
    totalBookings: 0,
    totalRevenueLKR: 0,
  };

  const bookingTrends = Array.isArray(data.bookingTrends) ? data.bookingTrends : [];
  const previousBookings = bookingTrends.slice(0, 3).reduce((total, item) => total + (item.bookings || 0), 0);
  const recentBookings = bookingTrends.slice(-3).reduce((total, item) => total + (item.bookings || 0), 0);
  const bookingGrowth = previousBookings > 0
    ? Math.round(((recentBookings - previousBookings) / previousBookings) * 100)
    : null;
  const verificationPie = Array.isArray(data.verificationPie) ? data.verificationPie : [];
  const pendingQueue = Array.isArray(data.pendingQueue) ? data.pendingQueue : [];
  const recentComplaints = Array.isArray(data.recentComplaints) ? data.recentComplaints : [];

  // SVG Chart Calculations for Booking Trends
  const chartW = 540;
  const chartH = 180;
  const padLeft = 40;
  const padRight = 20;
  const padTop = 20;
  const padBottom = 30;
  const plotW = chartW - padLeft - padRight;
  const plotH = chartH - padTop - padBottom;

  const maxVal = Math.max(
    80,
    ...bookingTrends.map((t) => Math.max(t.bookings || 0, t.confirmed || 0))
  );

  const getX = (idx) => {
    if (bookingTrends.length <= 1) return padLeft + plotW / 2;
    return padLeft + (idx / (bookingTrends.length - 1)) * plotW;
  };

  const getY = (val) => {
    return padTop + plotH - (val / maxVal) * plotH;
  };

  const bookingsPoints = bookingTrends.map((t, idx) => `${getX(idx)},${getY(t.bookings || 0)}`);
  const confirmedPoints = bookingTrends.map((t, idx) => `${getX(idx)},${getY(t.confirmed || 0)}`);

  const bookingsArea = bookingsPoints.length
    ? `M ${getX(0)},${padTop + plotH} L ${bookingsPoints.join(' L ')} L ${getX(
        bookingTrends.length - 1
      )},${padTop + plotH} Z`
    : '';

  const confirmedArea = confirmedPoints.length
    ? `M ${getX(0)},${padTop + plotH} L ${confirmedPoints.join(' L ')} L ${getX(
        bookingTrends.length - 1
      )},${padTop + plotH} Z`
    : '';

  // Donut chart calculations
  const pieTotal = verificationPie.reduce((acc, curr) => acc + (Number(curr.value) || 0), 0) || 1;
  const donutR = 48;
  const donutCircumference = 2 * Math.PI * donutR;
  let accumulatedPercent = 0;

  return (
    <div className="space-y-8 pb-16">
      {/* 1. Header Banner */}
      <div className="bg-[#09251C] text-white rounded-3xl p-6 sm:p-8 relative overflow-hidden shadow-lg">
        <div className="absolute right-0 top-0 w-80 h-80 bg-[#A55704]/10 rounded-full blur-3xl pointer-events-none" />
        <div className="relative z-10 flex flex-col md:flex-row md:items-center justify-between gap-6">
          <div className="space-y-2">
            <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-white/10 text-[#A55704] text-xs font-bold">
              <ShieldCheck className="w-3.5 h-3.5" /> University System Officer Dashboard
            </div>
            <h1 className="text-2xl sm:text-3xl font-extrabold tracking-tight">
              Administrative Control Center
            </h1>
            <p className="text-xs sm:text-sm text-[#F8EADC]/85 max-w-xl leading-relaxed">
              Real-time monitoring of student onboarding, utility bill verifications, booking compliance, and grievance arbitration.
            </p>
          </div>

          <div className="flex items-center gap-3">
            <Button
              variant="accent"
              size="md"
              icon={FileCheck}
              onClick={() => navigate('/admin/verification')}
            >
              Review Queue ({pendingQueue.length})
            </Button>
            <Button
              variant="secondary"
              size="md"
              icon={Activity}
              onClick={() => navigate('/admin/audit-logs')}
            >
              Audit Trail
            </Button>
          </div>
        </div>
      </div>

      {/* 2. Top KPI Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-6 gap-4">
        <MetricCard
          title="Students"
          value={kpis.totalStudents}
          subtitle="Registered undergraduates"
          icon={Users}
          color="green"
        />
        <MetricCard
          title="House Owners"
          value={kpis.totalOwners}
          subtitle="Boarding hosts"
          icon={Building}
          color="gold"
        />
        <MetricCard
          title="Properties"
          value={kpis.totalProperties}
          subtitle="Active campus lodgings"
          icon={Building}
          color="blue"
        />
        <MetricCard
          title="Verified Places"
          value={kpis.verifiedProperties}
          subtitle="CEB Utility Verified"
          icon={ShieldCheck}
          color="green"
        />
        <MetricCard
          title="Pending Reviews"
          value={kpis.pendingVerifications}
          subtitle="Action required"
          icon={Clock}
          color="gold"
        />
        <MetricCard
          title="Total Bookings"
          value={kpis.totalBookings}
          subtitle="Platform reservations"
          icon={CalendarCheck}
          color="purple"
        />
      </div>

      {/* 3. Analytics Visualizations */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
        {/* Monthly Booking Trends Area Chart (2 Cols) */}
        <div className="lg:col-span-2 bg-white rounded-3xl p-6 border border-[#E8D8C5] shadow-xs space-y-4 flex flex-col justify-between">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
            <div>
              <h3 className="text-base font-bold text-[#09251C]">Monthly Booking Growth & Inflow</h3>
              <p className="text-xs text-[#647168]">Undergraduate reservations over academic terms</p>
            </div>
            <div className="flex items-center gap-4 text-xs font-semibold">
              <div className="flex items-center gap-1.5">
                <span className="w-3 h-3 rounded-md bg-[#09251C]" />
                <span className="text-[#09251C]">Requests</span>
              </div>
              <div className="flex items-center gap-1.5">
                <span className="w-3 h-3 rounded-md bg-[#A55704]" />
                <span className="text-[#09251C]">Confirmed</span>
              </div>
              {bookingGrowth !== null && (
                <span className="text-[11px] font-bold text-emerald-700 bg-emerald-50 px-2 py-0.5 rounded-full border border-emerald-200">
                  {bookingGrowth > 0 ? '+' : ''}{bookingGrowth}% vs prior 3 months
                </span>
              )}
            </div>
          </div>

          {/* SVG Area Chart */}
          <div className="w-full relative">
            <svg
              viewBox={`0 0 ${chartW} ${chartH}`}
              className="w-full h-auto overflow-visible select-none"
            >
              <defs>
                <linearGradient id="gradientBookings" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stopColor="#09251C" stopOpacity="0.35" />
                  <stop offset="100%" stopColor="#09251C" stopOpacity="0.02" />
                </linearGradient>
                <linearGradient id="gradientConfirmed" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="0%" stopColor="#A55704" stopOpacity="0.4" />
                  <stop offset="100%" stopColor="#A55704" stopOpacity="0.05" />
                </linearGradient>
              </defs>

              {/* Gridlines & Y-Axis values */}
              {[0, 20, 40, 60, 80].map((tickVal) => {
                const yPos = getY(tickVal);
                return (
                  <g key={tickVal}>
                    <line
                      x1={padLeft}
                      y1={yPos}
                      x2={chartW - padRight}
                      y2={yPos}
                      stroke="#F8EADC"
                      strokeDasharray="3 3"
                    />
                    <text
                      x={padLeft - 8}
                      y={yPos + 3}
                      textAnchor="end"
                      fontSize="9"
                      fill="#647168"
                    >
                      {tickVal}
                    </text>
                  </g>
                );
              })}

              {/* Area Fills */}
              {bookingsArea && (
                <path d={bookingsArea} fill="url(#gradientBookings)" />
              )}
              {confirmedArea && (
                <path d={confirmedArea} fill="url(#gradientConfirmed)" />
              )}

              {/* Stroke Lines */}
              {bookingsPoints.length > 0 && (
                <polyline
                  fill="none"
                  stroke="#09251C"
                  strokeWidth="2.5"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  points={bookingsPoints.join(' ')}
                />
              )}
              {confirmedPoints.length > 0 && (
                <polyline
                  fill="none"
                  stroke="#A55704"
                  strokeWidth="2.5"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  points={confirmedPoints.join(' ')}
                />
              )}

              {/* Data points & X-axis labels */}
              {bookingTrends.map((t, idx) => {
                const cx = getX(idx);
                const cyBook = getY(t.bookings || 0);
                const cyConf = getY(t.confirmed || 0);
                const isHovered = hoveredTrendIndex === idx;

                return (
                  <g key={t.month || idx}>
                    {/* Vertical hover guide */}
                    {isHovered && (
                      <line
                        x1={cx}
                        y1={padTop}
                        x2={cx}
                        y2={padTop + plotH}
                        stroke="#09251C"
                        strokeWidth="1"
                        strokeDasharray="2 2"
                        opacity="0.5"
                      />
                    )}

                    {/* Bookings Point */}
                    <circle
                      cx={cx}
                      cy={cyBook}
                      r={isHovered ? 5 : 3.5}
                      fill="#09251C"
                      stroke="#FFFFFF"
                      strokeWidth="1.5"
                      className="transition-all"
                    />

                    {/* Confirmed Point */}
                    <circle
                      cx={cx}
                      cy={cyConf}
                      r={isHovered ? 5 : 3.5}
                      fill="#A55704"
                      stroke="#FFFFFF"
                      strokeWidth="1.5"
                      className="transition-all"
                    />

                    {/* X-axis Month Label */}
                    <text
                      x={cx}
                      y={padTop + plotH + 18}
                      textAnchor="middle"
                      fontSize="10"
                      fontWeight={isHovered ? 'bold' : 'normal'}
                      fill={isHovered ? '#09251C' : '#647168'}
                    >
                      {t.month}
                    </text>

                    {/* Invisible hover trigger area */}
                    <rect
                      x={cx - 25}
                      y={padTop}
                      width="50"
                      height={plotH + 20}
                      fill="transparent"
                      className="cursor-pointer"
                      onMouseEnter={() => setHoveredTrendIndex(idx)}
                      onMouseLeave={() => setHoveredTrendIndex(null)}
                    />
                  </g>
                );
              })}
            </svg>

            {/* Hover Tooltip Overlay */}
            {hoveredTrendIndex !== null && bookingTrends[hoveredTrendIndex] && (
              <div
                className="absolute z-20 pointer-events-none bg-white p-2.5 rounded-xl border border-[#E8D8C5] shadow-md text-xs -translate-x-1/2 -translate-y-full mb-2 transition-all"
                style={{
                  left: `${(getX(hoveredTrendIndex) / chartW) * 100}%`,
                  top: `${(getY(bookingTrends[hoveredTrendIndex].bookings || 0) / chartH) * 100}%`,
                }}
              >
                <div className="font-extrabold text-[#09251C] border-b border-gray-100 pb-1 mb-1">
                  {bookingTrends[hoveredTrendIndex].month} Term
                </div>
                <div className="space-y-0.5 text-[11px]">
                  <div className="flex items-center justify-between gap-3 text-[#09251C]">
                    <span>Requests:</span>
                    <strong>{bookingTrends[hoveredTrendIndex].bookings}</strong>
                  </div>
                  <div className="flex items-center justify-between gap-3 text-[#A55704]">
                    <span>Confirmed:</span>
                    <strong>{bookingTrends[hoveredTrendIndex].confirmed}</strong>
                  </div>
                  {bookingTrends[hoveredTrendIndex].revenue && (
                    <div className="flex items-center justify-between gap-3 text-gray-500 pt-0.5 border-t border-gray-50">
                      <span>Volume:</span>
                      <strong className="text-gray-800">
                        Rs. {bookingTrends[hoveredTrendIndex].revenue.toLocaleString()}
                      </strong>
                    </div>
                  )}
                </div>
              </div>
            )}
          </div>
        </div>

        {/* Verification Status Distribution Donut Chart (1 Col) */}
        <div className="bg-white rounded-3xl p-6 border border-[#E8D8C5] shadow-xs space-y-4 flex flex-col justify-between">
          <div>
            <h3 className="text-base font-bold text-[#09251C]">Utility Verification Pipeline</h3>
            <p className="text-xs text-[#647168]">Status of submitted CEB bills & deeds</p>
          </div>

          {/* SVG Donut Chart */}
          <div className="relative flex items-center justify-center my-2">
            <svg viewBox="0 0 140 140" className="w-44 h-44 -rotate-90">
              <circle
                cx="70"
                cy="70"
                r={donutR}
                fill="none"
                stroke="#F8EADC"
                strokeWidth="16"
              />
              {verificationPie.map((item, idx) => {
                const val = Number(item.value) || 0;
                const ratio = val / pieTotal;
                const strokeDash = ratio * donutCircumference;
                const strokeOffset = -(accumulatedPercent * donutCircumference);
                accumulatedPercent += ratio;

                const isHovered = hoveredPieIndex === idx;

                return (
                  <circle
                    key={item.name || idx}
                    cx="70"
                    cy="70"
                    r={donutR}
                    fill="none"
                    stroke={item.fill || '#09251C'}
                    strokeWidth={isHovered ? 20 : 16}
                    strokeDasharray={`${strokeDash} ${donutCircumference - strokeDash}`}
                    strokeDashoffset={strokeOffset}
                    strokeLinecap="round"
                    className="transition-all duration-300 cursor-pointer"
                    onMouseEnter={() => setHoveredPieIndex(idx)}
                    onMouseLeave={() => setHoveredPieIndex(null)}
                  />
                );
              })}
            </svg>

            {/* Donut Center Count */}
            <div className="absolute inset-0 flex flex-col items-center justify-center text-center pointer-events-none">
              <span className="text-2xl font-black text-[#09251C]">
                {hoveredPieIndex !== null
                  ? verificationPie[hoveredPieIndex]?.value || 0
                  : pieTotal}
              </span>
              <span className="text-[10px] text-[#647168] font-semibold uppercase tracking-wider">
                {hoveredPieIndex !== null
                  ? verificationPie[hoveredPieIndex]?.name
                  : 'Total Files'}
              </span>
            </div>
          </div>

          {/* Legend Grid */}
          <div className="grid grid-cols-2 gap-2 text-xs pt-2 border-t border-gray-100">
            {verificationPie.map((item, idx) => {
              const val = Number(item.value) || 0;
              const pct = Math.round((val / pieTotal) * 100);
              const isHovered = hoveredPieIndex === idx;

              return (
                <div
                  key={item.name || idx}
                  className={`flex items-center justify-between p-1.5 rounded-xl transition-colors cursor-pointer ${
                    isHovered ? 'bg-gray-100' : 'hover:bg-gray-50'
                  }`}
                  onMouseEnter={() => setHoveredPieIndex(idx)}
                  onMouseLeave={() => setHoveredPieIndex(null)}
                >
                  <div className="flex items-center gap-1.5 truncate">
                    <span
                      className="w-2.5 h-2.5 rounded-full shrink-0"
                      style={{ backgroundColor: item.fill || '#09251C' }}
                    />
                    <span className="text-[#09251C] text-[11px] font-medium truncate">
                      {item.name}
                    </span>
                  </div>
                  <span className="text-[#647168] text-[11px] font-bold shrink-0 ml-1">
                    {val} ({pct}%)
                  </span>
                </div>
              );
            })}
          </div>
        </div>
      </div>

      {/* 4. Action Queue: Pending Verifications & Recent Complaints */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-8">
        {/* Pending Verification Submissions Queue */}
        <div className="bg-white rounded-3xl p-6 border border-[#E8D8C5] shadow-xs space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h3 className="text-base font-bold text-[#09251C] flex items-center gap-2">
                <Clock className="w-4 h-4 text-[#A55704]" /> Verification Review Queue
              </h3>
              <p className="text-xs text-[#647168]">House owners waiting for electricity utility confirmation</p>
            </div>
            <button
              type="button"
              onClick={() => navigate('/admin/verification')}
              className="text-xs font-bold text-[#09251C] hover:underline cursor-pointer"
            >
              Open Queue ({pendingQueue.length})
            </button>
          </div>

          {pendingQueue.length === 0 ? (
            <div className="p-8 text-center text-xs text-[#647168]">
              All owner verifications are up to date!
            </div>
          ) : (
            <div className="divide-y divide-gray-100">
              {pendingQueue.slice(0, 5).map((item) => (
                <div key={item.id} className="py-3 flex items-center justify-between gap-4">
                  <div>
                    <div className="font-bold text-xs text-[#09251C]">{item.ownerName}</div>
                    <div className="text-[11px] text-[#647168] truncate max-w-xs">{item.propertyAddress}</div>
                    <div className="text-[10px] text-[#09251C] font-mono mt-0.5">{item.electricityAccount}</div>
                  </div>

                  <Button
                    variant="primary"
                    size="sm"
                    onClick={() => navigate('/admin/verification')}
                  >
                    Inspect Bill
                  </Button>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Recent Grievances / Complaints */}
        <div className="bg-white rounded-3xl p-6 border border-[#E8D8C5] shadow-xs space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h3 className="text-base font-bold text-[#09251C] flex items-center gap-2">
                <AlertTriangle className="w-4 h-4 text-rose-500" /> Active Student Grievances
              </h3>
              <p className="text-xs text-[#647168]">Grievances needing administrative review</p>
            </div>
            <button
              type="button"
              onClick={() => navigate('/admin/complaints')}
              className="text-xs font-bold text-[#09251C] hover:underline cursor-pointer"
            >
              All Complaints
            </button>
          </div>

          {recentComplaints.length === 0 ? (
            <div className="p-8 text-center text-xs text-[#647168]">No complaints reported.</div>
          ) : (
            <div className="divide-y divide-gray-100">
              {recentComplaints.slice(0, 4).map((c) => (
                <div key={c.id} className="py-3 space-y-1">
                  <div className="flex items-center justify-between text-xs">
                    <span className="font-bold text-[#09251C]">{c.title}</span>
                    <Badge status={c.status} />
                  </div>
                  <div className="text-[11px] text-[#647168]">
                    Against {c.targetName || 'Property'} • Filed by {c.submittedBy || 'Student'} ({c.submittedAt ? new Date(c.submittedAt).toLocaleDateString() : 'Recent'})
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default AdminDashboard;
