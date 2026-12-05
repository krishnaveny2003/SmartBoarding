import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { useApp } from '../../context/AppContext';
import notificationService from '../../services/notificationService';
import Button from '../../components/common/Button';
import EmptyState from '../../components/common/EmptyState';
import { Bell, CheckCheck, Clock, CalendarCheck, CreditCard, ShieldCheck, ArrowRight } from 'lucide-react';

export const Notifications = () => {
  const { user } = useAuth();
  const { refreshNotifications } = useApp();
  const navigate = useNavigate();

  const [notifications, setNotifications] = useState([]);
  const [filter, setFilter] = useState('all'); // 'all' | 'unread'
  const [loading, setLoading] = useState(true);

  const loadNotifs = async () => {
    setLoading(true);
    try {
      const data = await notificationService.getNotifications();
      setNotifications(data);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadNotifs();
  }, [user]);

  const handleMarkAsRead = async (id, link, e) => {
    e.stopPropagation();
    await notificationService.markAsRead(id);
    refreshNotifications();
    loadNotifs();
    if (link && link !== '#') {
      navigate(link);
    }
  };

  const handleMarkAllRead = async () => {
    await notificationService.markAllAsRead();
    refreshNotifications();
    loadNotifs();
  };

  const filtered = notifications.filter((n) => (filter === 'unread' ? !n.isRead : true));

  const getCategoryIcon = (cat) => {
    switch (cat) {
      case 'Booking':
        return <CalendarCheck className="w-4 h-4 text-emerald-600" />;
      case 'Payment':
        return <CreditCard className="w-4 h-4 text-blue-600" />;
      case 'Verification':
        return <ShieldCheck className="w-4 h-4 text-[#A55704]" />;
      default:
        return <Bell className="w-4 h-4 text-[#09251C]" />;
    }
  };

  return (
    <div className="space-y-6 pb-16 max-w-4xl mx-auto">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-[#09251C] tracking-tight">
            Notification Center
          </h1>
          <p className="text-xs text-[#647168] mt-0.5">
            Real-time updates on your bookings, payments, and owner communications
          </p>
        </div>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={handleMarkAllRead}
            className="px-3.5 py-2 rounded-xl border border-[#E8D8C5] bg-white hover:bg-gray-50 text-xs font-bold text-[#09251C] flex items-center gap-1.5 shadow-2xs cursor-pointer"
          >
            <CheckCheck className="w-4 h-4" /> Mark All as Read
          </button>
        </div>
      </div>

      {/* Filter tabs */}
      <div className="flex gap-2 border-b border-[#E8D8C5] pb-2">
        <button
          type="button"
          onClick={() => setFilter('all')}
          className={`px-3 py-1.5 rounded-lg text-xs font-bold transition-colors cursor-pointer ${
            filter === 'all' ? 'bg-[#09251C] text-white' : 'text-[#647168] hover:text-[#09251C]'
          }`}
        >
          All Notifications ({notifications.length})
        </button>
        <button
          type="button"
          onClick={() => setFilter('unread')}
          className={`px-3 py-1.5 rounded-lg text-xs font-bold transition-colors cursor-pointer ${
            filter === 'unread' ? 'bg-[#09251C] text-white' : 'text-[#647168] hover:text-[#09251C]'
          }`}
        >
          Unread Only ({notifications.filter((n) => !n.isRead).length})
        </button>
      </div>

      {/* Notifications list */}
      {loading ? (
        <div className="py-20 text-center text-xs text-[#647168]">Loading notifications...</div>
      ) : filtered.length === 0 ? (
        <EmptyState
          icon={Bell}
          title="No notifications found"
          description="You are all caught up! New alerts regarding bookings and payments will appear here."
        />
      ) : (
        <div className="space-y-3">
          {filtered.map((n) => (
            <div
              key={n.id}
              onClick={(e) => handleMarkAsRead(n.id, n.link, e)}
              className={`p-4 rounded-2xl border transition-all flex items-start justify-between gap-4 cursor-pointer ${
                n.isRead
                  ? 'bg-white border-[#E8D8C5]'
                  : 'bg-[#F8EADC]/30 border-[#09251C]/20 shadow-xs'
              }`}
            >
              <div className="flex items-start gap-3.5">
                <div className="p-2.5 rounded-xl bg-white border border-[#E8D8C5] shrink-0 mt-0.5">
                  {getCategoryIcon(n.category)}
                </div>
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    <span className="text-xs font-bold text-[#09251C]">{n.title}</span>
                    {!n.isRead && (
                      <span className="w-2 h-2 rounded-full bg-[#A55704]" />
                    )}
                    <span className="text-[10px] text-[#647168]">
                      • {new Date(n.createdAt).toLocaleDateString()}
                    </span>
                  </div>
                  <p className="text-xs text-[#647168] leading-relaxed max-w-xl">{n.message}</p>
                </div>
              </div>

              {n.link && (
                <div className="shrink-0 self-center">
                  <span className="text-xs font-bold text-[#09251C] flex items-center gap-1 hover:underline">
                    View <ArrowRight className="w-3.5 h-3.5" />
                  </span>
                </div>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
};

export default Notifications;
