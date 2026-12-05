import React, { useState, useEffect, useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { useApp } from '../../context/AppContext';
import studentDashboardService from '../../services/studentDashboardService';
import MetricCard from '../../components/cards/MetricCard';
import PropertyCard from '../../components/cards/PropertyCard';
import Badge from '../../components/common/Badge';
import Button from '../../components/common/Button';
import {
  Compass,
  Heart,
  CalendarCheck,
  Clock,
  Sparkles,
  Search,
  Bell,
  ArrowRight,
  ShieldCheck,
  Building,
} from 'lucide-react';

export const StudentDashboard = () => {
  const { user } = useAuth();
  const { favorites } = useApp();
  const navigate = useNavigate();

  const [compatibleProperties, setCompatibleProperties] = useState([]);
  const [recentBookings, setRecentBookings] = useState([]);
  const [bookingSummary, setBookingSummary] = useState({});
  const [recentNotifications, setRecentNotifications] = useState([]);
  const [loading, setLoading] = useState(true);
  const [dashboardError, setDashboardError] = useState('');
  const [quickKeyword, setQuickKeyword] = useState('');

  const loadDashboardData = useCallback(async () => {
    setLoading(true);
    setDashboardError('');
    try {
      const dashboard = await studentDashboardService.getDashboard();
      setCompatibleProperties(dashboard.recommendedProperties || []);
      setRecentBookings(dashboard.recentBookings || []);
      setBookingSummary(dashboard.bookingSummary || {});
      setRecentNotifications([]);
    } catch (error) {
      setDashboardError(error.message || 'Could not load dashboard recommendations.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    const refreshOnFocus = () => {
      void loadDashboardData();
    };
    void loadDashboardData();
    window.addEventListener('focus', refreshOnFocus);
    return () => window.removeEventListener('focus', refreshOnFocus);
  }, [loadDashboardData, user]);

  const activeBookingsCount = Number(bookingSummary.activeBookings || 0);
  const pendingBookingsCount = Number(bookingSummary.pendingBookings || 0);

  const handleQuickSearch = (e) => {
    e.preventDefault();
    navigate(`/student/find?keyword=${encodeURIComponent(quickKeyword)}`);
  };

  return (
    <div className="space-y-8">
      {/* 1. Welcome Header Banner */}
      <div className="bg-[#09251C] text-white rounded-3xl p-6 sm:p-8 relative overflow-hidden shadow-lg">
        <div className="absolute right-0 top-0 w-80 h-80 bg-[#A55704]/10 rounded-full blur-3xl pointer-events-none" />
        <div className="relative z-10 flex flex-col md:flex-row md:items-center justify-between gap-6">
          <div className="space-y-2">
            <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-white/10 text-[#A55704] text-xs font-bold">
              <ShieldCheck className="w-3.5 h-3.5" /> Verified University Student
            </div>
            <h1 className="text-2xl sm:text-3xl font-extrabold tracking-tight">
              Ayubowan & Welcome! 👋
            </h1>
            <p className="text-xs sm:text-sm text-[#F8EADC]/80 max-w-xl leading-relaxed">
              {[user?.universityName, user?.degreeProgram, user?.studentId].filter(Boolean).join(' • ')}
            </p>
          </div>

          <div className="flex items-center gap-3">
            <Button
              variant="accent"
              size="md"
              icon={Sparkles}
              onClick={() => navigate('/student/ai-assistant')}
            >
              Ask AI Assistant
            </Button>
            <Button
              variant="secondary"
              size="md"
              icon={Compass}
              onClick={() => navigate('/student/find')}
            >
              Explore Boarding
            </Button>
          </div>
        </div>
      </div>

      {/* 2. Key Metrics Row */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
        <MetricCard
          title="Compatible Places"
          value={compatibleProperties.length}
          subtitle={`Near ${user?.universityName?.split(' ')[2] || 'Campus'}`}
          icon={Building}
          color="green"
        />
        <MetricCard
          title="Saved Wishlist"
          value={favorites.length}
          subtitle="Saved properties"
          icon={Heart}
          color="gold"
        />
        <MetricCard
          title="Active Bookings"
          value={activeBookingsCount}
          subtitle="Confirmed residence"
          icon={CalendarCheck}
          color="blue"
        />
        <MetricCard
          title="Pending Requests"
          value={pendingBookingsCount}
          subtitle="Awaiting owner / payment"
          icon={Clock}
          color="purple"
        />
      </div>

      {/* 3. Quick Search Bar Widget */}
      <div className="bg-white rounded-2xl p-5 border border-[#E8D8C5] shadow-xs">
        <form onSubmit={handleQuickSearch} className="flex flex-col sm:flex-row items-center gap-3">
          <div className="relative flex-1 w-full">
            <Search className="w-4 h-4 text-[#647168] absolute left-3.5 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={quickKeyword}
              onChange={(e) => setQuickKeyword(e.target.value)}
              placeholder="Quick search by location, street, or amenities (e.g. Dalugama AC, Kiribathgoda Wi-Fi)..."
              className="w-full pl-10 pr-4 py-2.5 text-xs sm:text-sm rounded-xl border border-[#E8D8C5] bg-[#F8EADC] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#09251C]"
            />
          </div>
          <Button type="submit" variant="primary" size="md" className="w-full sm:w-auto">
            Search Now
          </Button>
        </form>
      </div>

      {/* 4. Recent Booking Activity & Notifications Grid */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
        {/* Recent Bookings (2 Cols) */}
        <div className="lg:col-span-2 bg-white rounded-3xl p-6 border border-[#E8D8C5] shadow-xs space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h3 className="text-base font-bold text-[#09251C]">Recent Booking Activity</h3>
              <p className="text-xs text-[#647168]">Current room requests and confirmed reservations</p>
            </div>
            <button
              type="button"
              onClick={() => navigate('/student/bookings')}
              className="text-xs font-bold text-[#09251C] hover:underline flex items-center gap-1"
            >
              View all <ArrowRight className="w-3.5 h-3.5" />
            </button>
          </div>

          {recentBookings.length === 0 ? (
            <div className="text-center py-8 text-xs text-[#647168]">
              No active bookings yet. Start by finding a verified boarding place!
            </div>
          ) : (
            <div className="divide-y divide-gray-100">
              {recentBookings.slice(0, 3).map((b) => (
                <div key={b.id} className="py-3.5 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                  <div className="space-y-1">
                    <div className="flex items-center gap-2">
                      <span className="font-bold text-xs text-[#09251C]">{b.propertyName}</span>
                      <Badge status={b.status} />
                    </div>
                    <div className="text-xs text-[#647168]">
                      {b.roomNumber} ({b.roomType})
                      {b.bedNumber ? ` • Bed ${b.bedNumber}` : ''} • Move-in: {b.moveInDate}
                    </div>
                  </div>

                  <div className="flex items-center justify-between sm:justify-end gap-3">
                    <div className="text-right">
                      <div className="text-xs font-extrabold text-[#09251C]">
                        Rs. {Number(b.monthlyRent).toLocaleString()}
                      </div>
                      <div className="text-[10px] text-[#647168]">/ month</div>
                    </div>
                    {b.status === 'Payment Pending' && (
                      <button
                        type="button"
                        onClick={() => navigate('/student/payments')}
                        className="px-3 py-1.5 rounded-lg bg-[#A55704] text-[#09251C] text-xs font-bold hover:bg-[#824304]"
                      >
                        Pay Now
                      </button>
                    )}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Recent Notifications (1 Col) */}
        <div className="bg-white rounded-3xl p-6 border border-[#E8D8C5] shadow-xs space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="text-base font-bold text-[#09251C] flex items-center gap-2">
              <Bell className="w-4 h-4 text-[#A55704]" /> Notifications
            </h3>
            <button
              type="button"
              onClick={() => navigate('/student/notifications')}
              className="text-xs font-bold text-[#09251C] hover:underline"
            >
              See all
            </button>
          </div>

          <div className="space-y-3">
            {recentNotifications.map((notif) => (
              <div
                key={notif.id}
                onClick={() => navigate(notif.link || '/student/notifications')}
                className="p-3 rounded-2xl bg-[#F8EADC] border border-[#E8D8C5] hover:bg-[#F8EADC]/50 transition-colors cursor-pointer space-y-1"
              >
                <div className="flex items-center justify-between">
                  <span className="text-xs font-bold text-[#09251C]">{notif.title}</span>
                  <span className="text-[10px] text-[#647168]">{notif.category}</span>
                </div>
                <p className="text-xs text-[#647168] line-clamp-2 leading-relaxed">
                  {notif.message}
                </p>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* 5. Recommended Accommodations Grid */}
      <div className="space-y-4">
        <div className="flex items-center justify-between">
          <div>
            <h3 className="text-lg font-bold text-[#09251C]">
              Recommended for You
            </h3>
            <p className="text-xs text-[#647168]">
              Verified, active accommodations across all boarding gender categories
            </p>
          </div>
          <button
            type="button"
            onClick={() => navigate('/student/find')}
            className="text-xs font-bold text-[#09251C] hover:underline flex items-center gap-1"
          >
            Browse all <ArrowRight className="w-3.5 h-3.5" />
          </button>
        </div>

        {dashboardError ? (
          <div className="rounded-2xl border border-red-200 bg-red-50 p-5 text-sm text-red-800" role="alert">
            <p>{dashboardError}</p>
            <button type="button" onClick={loadDashboardData} className="mt-2 font-bold underline">
              Retry
            </button>
          </div>
        ) : loading ? (
          <p className="py-6 text-center text-sm text-[#647168]">Loading compatible accommodations…</p>
        ) : compatibleProperties.length === 0 ? (
          <p className="rounded-2xl border border-[#E8D8C5] bg-white p-6 text-center text-sm text-[#647168]">
            No verified, active accommodations are currently available. The dashboard refreshes when you return to this page.
          </p>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-6">
            {compatibleProperties.map((prop) => (
              <PropertyCard key={prop.id} property={prop} />
            ))}
          </div>
        )}
      </div>
    </div>
  );
};

export default StudentDashboard;
