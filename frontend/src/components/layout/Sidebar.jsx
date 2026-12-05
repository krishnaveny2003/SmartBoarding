import React from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { useApp } from '../../context/AppContext';
import BrandWordmark from '../common/BrandWordmark';
import {
  Home,
  Compass,
  Heart,
  CalendarCheck,
  CreditCard,
  MessageSquareWarning,
  Sparkles,
  Bell,
  Building,
  BedDouble,
  Inbox,
  ShieldCheck,
  UserCheck,
  Users,
  Building2,
  FileText,
  Activity,
  LogOut,
  X,
  Settings,
  LayoutDashboard,
  Wallet,
  Flag,
  History,
} from 'lucide-react';

export const Sidebar = ({ role = 'student', isOpen = false, onClose }) => {
  const { user, logout } = useAuth();
  const { unreadNotifications, favorites } = useApp();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const studentLinks = [
    { label: 'Dashboard', path: '/student/dashboard', icon: LayoutDashboard },
    { label: 'Find Boarding', path: '/student/find', icon: Compass },
    { label: 'Favorites', path: '/student/favorites', icon: Heart, count: favorites.length },
    { label: 'My Bookings', path: '/student/bookings', icon: CalendarCheck },
    { label: 'Payments', path: '/student/payments', icon: Wallet },
    { label: 'Reviews & Reports', path: '/student/reviews-complaints', icon: MessageSquareWarning },
    { label: 'AI Assistant', path: '/student/ai-assistant', icon: Sparkles, badge: 'Smart' },
  ];

  const ownerLinks = [
    { label: 'Dashboard', path: '/owner/dashboard', icon: LayoutDashboard },
    { label: 'My Properties', path: '/owner/properties', icon: Home },
    { label: 'Rooms & Availability', path: '/owner/rooms', icon: BedDouble },
    { label: 'Booking Requests', path: '/owner/booking-requests', icon: Inbox },
    { label: 'Payment Status', path: '/owner/payments', icon: Wallet },
    { label: 'Profile & Verification', path: '/owner/verification', icon: ShieldCheck },
    { label: 'Complaints', path: '/owner/complaints', icon: Flag },
    { label: 'Notifications', path: '/owner/notifications', icon: Bell, count: unreadNotifications },
    { label: 'Owner Profile', path: '/owner/profile', icon: UserCheck },
  ];

  const adminLinks = [
    { label: 'Overview', path: '/admin/dashboard', icon: LayoutDashboard },
    { label: 'Verifications', path: '/admin/verification', icon: ShieldCheck, badge: 'Queue' },
    { label: 'Users', path: '/admin/students', icon: Users },
    { label: 'Listings', path: '/admin/properties', icon: Home },
    { label: 'Bookings & Payments', path: '/admin/monitoring', icon: Wallet },
    { label: 'Complaints & Moderation', path: '/admin/complaints', icon: Flag },
    { label: 'Audit History', path: '/admin/audit-logs', icon: History },
    { label: 'Notifications', path: '/admin/notifications', icon: Bell },
    { label: 'System Settings', path: '/admin/settings', icon: Settings },
  ];

  let links = studentLinks;
  let workspaceLabel = 'STUDENT WORKSPACE';
  let guidanceTitle = 'Verified Living, Made Simpler';
  let guidanceText = 'Browse verified Ceylon Electricity Board boarding houses near your university campus.';

  if (role === 'owner') {
    links = ownerLinks;
    workspaceLabel = 'OWNER WORKSPACE';
    guidanceTitle = 'Your properties. Your workspace.';
    guidanceText = 'Only your listings and booking requests are shown.';
  } else if (role === 'admin') {
    links = adminLinks;
    workspaceLabel = 'ADMINISTRATION';
    guidanceTitle = 'Trust, with a clear trail.';
    guidanceText = 'Review evidence carefully. Every decision is recorded.';
  }

  return (
    <>
      {/* Mobile backdrop */}
      {isOpen && (
        <div
          className="fixed inset-0 bg-black/50 z-40 lg:hidden"
          onClick={onClose}
        />
      )}

      <aside
        className={`fixed top-0 bottom-0 left-0 z-50 w-64 bg-[#09251C] border-r border-white/10 flex flex-col justify-between transition-transform duration-200 lg:translate-x-0 ${
          isOpen ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <div className="flex flex-col h-full overflow-hidden">
          {/* Top Brand Banner */}
          <div className="h-20 px-5 border-b border-white/10 flex items-center justify-between shrink-0">
            <NavLink to="/" className="flex items-center gap-2.5">
              <div className="w-9 h-9 rounded-xl bg-[#F3D2AF] flex items-center justify-center text-[#09251C] shadow-xs">
                <Home className="w-5 h-5" />
              </div>
              <div className="leading-tight">
                <div className="flex items-center gap-1">
                  <BrandWordmark onDark className="text-xl" />
                  <span className="text-[9px] font-bold uppercase tracking-wider px-1 py-0.2 rounded bg-[#F3D2AF] text-[#09251C]">
                    LK
                  </span>
                </div>
                <p className="text-[10px] text-[#F8EADC]/70 font-medium">Smart Student Boarding</p>
              </div>
            </NavLink>
            <button
              type="button"
              onClick={onClose}
              className="lg:hidden p-1.5 rounded-lg text-[#F8EADC]/80 hover:bg-white/10"
            >
              <X className="w-5 h-5" />
            </button>
          </div>

          {/* Navigation Links List */}
          <div className="px-3 py-4 space-y-1 overflow-y-auto flex-1">
            <p className="px-3 pb-2 text-[10px] font-bold text-[#F3D2AF]/70 uppercase tracking-[0.16em]">
              {workspaceLabel}
            </p>

            {links.map((item) => {
              const Icon = item.icon;
              return (
                <NavLink
                  key={item.path}
                  to={item.path}
                  onClick={onClose}
                  className={({ isActive }) =>
                    `relative flex items-center justify-between px-3 py-3 rounded-xl text-sm font-medium transition-all ${
                      isActive
                        ? 'before:absolute before:left-0 before:top-2 before:bottom-2 before:w-1 before:rounded-full before:bg-[#A55704] bg-[#F3D2AF] text-[#09251C] font-bold shadow-[0_8px_24px_rgba(243,210,175,.12)]'
                        : 'text-white/75 hover:text-white hover:bg-white/8'
                    }`
                  }
                >
                  <div className="flex items-center gap-2.5">
                    <Icon className="w-4 h-4 shrink-0" />
                    <span>{item.label}</span>
                  </div>

                  <div className="flex items-center gap-1.5">
                    {item.badge && (
                      <span className="px-1.5 py-0.5 text-[9px] font-bold uppercase rounded-md bg-[#09251C] text-white">
                        {item.badge}
                      </span>
                    )}
                    {typeof item.count === 'number' && item.count > 0 && (
                      <span className="px-1.5 py-0.5 text-[10px] font-bold rounded-full bg-[#F8EADC] text-[#09251C]">
                        {item.count}
                      </span>
                    )}
                  </div>
                </NavLink>
              );
            })}

            {/* Workspace Guidance */}
            <div className="mt-4 mx-1 p-3.5 rounded-xl bg-white/8 border border-white/10 space-y-1">
              <div className="flex items-center gap-1.5 text-xs font-semibold text-[#F3D2AF]">
                <ShieldCheck className="w-4 h-4" />
                <span>{guidanceTitle}</span>
              </div>
              <p className="text-[11px] text-white/65 leading-relaxed">
                {guidanceText}
              </p>
            </div>
          </div>

          {/* Bottom User info & Logout */}
          <div className="p-4 border-t border-white/10 bg-[#061913] shrink-0">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2.5 truncate">
                <div className="w-9 h-9 rounded-full bg-[#F3D2AF] text-[#09251C] font-bold text-xs flex items-center justify-center shrink-0">
                  {role === 'admin' ? 'AD' : role === 'owner' ? 'HO' : 'ST'}
                </div>
                <div className="truncate">
                  <div className="text-xs font-bold text-white truncate">
                    {role === 'admin'
                      ? 'Administrator'
                      : role === 'owner'
                      ? 'House Owner'
                      : 'Undergraduate'}
                  </div>
                  <div className="text-[10px] text-[#F8EADC]/65 truncate">
                    {user?.email || ''}
                  </div>
                </div>
              </div>

              <button
                type="button"
                onClick={handleLogout}
                title="Logout"
                className="p-1.5 text-[#647168] hover:text-rose-600 hover:bg-rose-50 rounded-lg transition-colors cursor-pointer"
              >
                <LogOut className="w-4 h-4" />
              </button>
            </div>
          </div>
        </div>
      </aside>
    </>
  );
};

export default Sidebar;
