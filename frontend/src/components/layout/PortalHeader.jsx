import React from 'react';
import { Menu, Bell } from 'lucide-react';
import { Link } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { useApp } from '../../context/AppContext';
import BrandWordmark from '../common/BrandWordmark';

export const PortalHeader = ({ onOpenSidebar, title = 'Dashboard' }) => {
  const { user } = useAuth();
  const { unreadNotifications } = useApp();

  const getNotificationLink = () => {
    if (user?.role === 'student') return '/student/notifications';
    if (user?.role === 'owner') return '/owner/notifications';
    return '/admin/notifications';
  };

  return (
    <header className="h-16 sm:h-20 bg-[#FFFDFC]/95 backdrop-blur-xl border-b border-[#E8D8C5] px-4 sm:px-8 flex items-center justify-between sticky top-0 z-30">
      <div className="flex items-center gap-3">
        <button
          type="button"
          onClick={onOpenSidebar}
          className="lg:hidden p-2 rounded-xl text-[#09251C] hover:bg-gray-100 cursor-pointer"
        >
          <Menu className="w-5 h-5" />
        </button>

        <div>
          <h1 className="text-base sm:text-lg font-bold text-[#09251C] tracking-tight">
            {title}
          </h1>
          <p className="text-[11px] text-[#647168] hidden sm:block">
            <BrandWordmark className="text-[11px]" /> Smart Student Boarding Platform
          </p>
        </div>
      </div>

      <div className="flex items-center gap-3 sm:gap-4">
        {/* Notification Bell */}
        <Link
          to={getNotificationLink()}
          className="relative p-2 rounded-xl text-[#647168] hover:text-[#09251C] hover:bg-[#F8EADC] transition-colors"
          title="Notifications"
        >
          <Bell className="w-5 h-5" />
          {unreadNotifications > 0 && (
            <span className="absolute top-1 right-1 w-4 h-4 bg-rose-500 text-white rounded-full text-[10px] font-bold flex items-center justify-center">
              {unreadNotifications}
            </span>
          )}
        </Link>

        {/* User Avatar & Role */}
        <div className="hidden sm:flex items-center gap-2.5 pl-3 border-l border-[#E8D8C5]">
          <img
            src={user?.avatar || 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?auto=format&fit=crop&w=150&q=80'}
            alt="User profile"
            className="w-8 h-8 rounded-full object-cover border border-[#E8D8C5]"
          />
          <div className="text-left">
            <div className="text-xs font-bold text-[#09251C] leading-tight">
              {user?.role === 'admin'
                ? 'System Administrator'
                : user?.role === 'owner'
                ? 'Verified House Owner'
                : 'University Undergraduate'}
            </div>
            <div className="text-[10px] text-[#647168]">
              {user?.email || ''}
            </div>
          </div>
        </div>
      </div>
    </header>
  );
};

export default PortalHeader;
