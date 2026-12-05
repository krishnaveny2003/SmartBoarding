import React, { createContext, useContext, useState, useEffect } from 'react';
import propertyService from '../services/propertyService';
import comparisonService from '../services/comparisonService';
import notificationService from '../services/notificationService';
import { useAuth } from './AuthContext';

const AppContext = createContext(null);

export const AppProvider = ({ children }) => {
  const { user } = useAuth();
  const [favorites, setFavorites] = useState([]);
  const [compareList, setCompareList] = useState([]);
  const [unreadNotifications, setUnreadNotifications] = useState(0);
  const [favoriteError, setFavoriteError] = useState('');
  const [notificationError, setNotificationError] = useState('');

  useEffect(() => {
    let active = true;
    if (!user || String(user.role).toLowerCase() !== 'student') {
      setFavorites([]);
      setFavoriteError('');
      return () => { active = false; };
    }

    propertyService.getFavorites()
      .then((propertyIds) => {
        if (active) {
          setFavorites(propertyIds);
          setFavoriteError('');
        }
      })
      .catch((error) => {
        if (active) setFavoriteError(error.message);
      });

    return () => { active = false; };
  }, [user?.id, user?.role]);

  useEffect(() => {
    let active = true;
    if (!user || String(user.role).toLowerCase() !== 'student') {
      setCompareList([]);
      return () => { active = false; };
    }

    comparisonService.getComparison()
      .then((properties) => {
        if (active) setCompareList(properties);
      })
      .catch((error) => {
        if (active) window.alert(error.message || 'Unable to load your comparison.');
      });

    return () => { active = false; };
  }, [user?.id, user?.role]);

  const refreshNotifications = async () => {
    if (!user) {
      setUnreadNotifications(0);
      setNotificationError('');
      return;
    }
    try {
      const notifs = await notificationService.getNotifications();
      const unread = notifs.filter((n) => !n.isRead).length;
      setUnreadNotifications(unread);
      setNotificationError('');
    } catch (error) {
      setNotificationError(error.message);
      throw error;
    }
  };

  useEffect(() => {
    refreshNotifications().catch(() => {});
  }, [user]);

  const toggleFavorite = async (propertyId) => {
    const updated = await propertyService.toggleFavorite(propertyId, favorites.includes(propertyId));
    setFavorites(updated);
    setFavoriteError('');
    return updated.includes(propertyId);
  };

  const isFavorite = (propertyId) => {
    return favorites.includes(propertyId);
  };

  const addToCompare = async (property) => {
    try {
      const updated = await comparisonService.addProperty(property.id);
      setCompareList(updated);
      return true;
    } catch (error) {
      window.alert(error.message || 'Unable to add this property to comparison.');
      return false;
    }
  };

  const removeFromCompare = async (propertyId) => {
    try {
      setCompareList(await comparisonService.removeProperty(propertyId));
    } catch (error) {
      window.alert(error.message || 'Unable to remove this property from comparison.');
    }
  };

  const clearCompare = async () => {
    try {
      await comparisonService.clearComparison();
      setCompareList([]);
    } catch (error) {
      window.alert(error.message || 'Unable to clear the comparison.');
    }
  };

  const value = {
    favorites,
    toggleFavorite,
    isFavorite,
    compareList,
    addToCompare,
    removeFromCompare,
    clearCompare,
    unreadNotifications,
    favoriteError,
    notificationError,
    refreshNotifications,
  };

  return <AppContext.Provider value={value}>{children}</AppContext.Provider>;
};

export const useApp = () => {
  const context = useContext(AppContext);
  if (!context) {
    throw new Error('useApp must be used within an AppProvider');
  }
  return context;
};

export default AppContext;
