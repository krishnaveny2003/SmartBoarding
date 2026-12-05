import React, { useState, useEffect } from 'react';
import { FiMenu, FiBell, FiLogOut, FiSun, FiMoon } from 'react-icons/fi';
import { useAuth } from '../../context/AuthContext';
import { useNavigate } from 'react-router-dom';
import notificationService from '../../services/notificationService';

export const Navbar = ({ onToggleSidebar }) => {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [unreadCount, setUnreadCount] = useState(0);
  const [theme, setTheme] = useState(localStorage.getItem('theme') || 'light');

  // Sync theme
  useEffect(() => {
    document.documentElement.setAttribute('data-theme', theme);
    localStorage.setItem('theme', theme);
  }, [theme]);

  useEffect(() => {
    if (!user?.id) {
      setUnreadCount(0);
      return;
    }

    let active = true;
    notificationService.getNotifications(user.id)
      .then((notifications) => {
        if (active) setUnreadCount(notifications.filter((notification) => !notification.isRead).length);
      })
      .catch((error) => {
        if (active) console.error('Unable to load notifications:', error.message);
      });

    return () => {
      active = false;
    };
  }, [user?.id]);

  const toggleTheme = () => {
    setTheme(prev => prev === 'light' ? 'dark' : 'light');
  };

  return (
    <nav className="navbar">
      <div className="navbar-left">
        <button className="navbar-toggle" onClick={onToggleSidebar}>
          <FiMenu />
        </button>
        <span className="navbar-title">HMS Management Portal</span>
      </div>

      <div className="navbar-right">
        {/* Theme Toggle */}
        <button 
          className="navbar-icon-btn" 
          onClick={toggleTheme} 
          title={`Switch to ${theme === 'light' ? 'Dark' : 'Light'} Mode`}
        >
          {theme === 'light' ? <FiMoon /> : <FiSun />}
        </button>

        {/* Notifications Icon with Badge */}
        <button 
          className="navbar-icon-btn" 
          onClick={() => navigate('/notifications')}
          title="Notifications"
        >
          <FiBell />
          {unreadCount > 0 && <span className="navbar-badge">{unreadCount}</span>}
        </button>

        {/* User Profile */}
        <div className="navbar-profile">
          <div className="navbar-avatar">
            {user?.role === 'ROLE_ADMIN' || user?.role === 'admin' ? 'A' : 'U'}
          </div>
          <div className="navbar-user-info">
            <span className="navbar-username">
              {user?.role === 'ROLE_ADMIN' || user?.role === 'admin'
                ? 'System Administrator'
                : user?.role === 'owner'
                ? 'House Owner'
                : 'Undergraduate'}
            </span>
            <span className="navbar-userrole">{user?.email || 'Authenticated Portal'}</span>
          </div>
        </div>

        {/* Quick Logout */}
        <button 
          className="navbar-icon-btn" 
          onClick={logout} 
          title="Logout"
          style={{ marginLeft: '0.25rem' }}
        >
          <FiLogOut />
        </button>
      </div>
    </nav>
  );
};

export default Navbar;
