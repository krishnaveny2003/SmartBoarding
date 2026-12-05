import api from './api';

export const notificationService = {
  async getNotifications(userId = null) {
    return (await api.get('/notifications')).data;
  },

  async markAsRead(notificationId) {
    return (await api.put(`/notifications/${notificationId}/read`)).data;
  },

  async markAllAsRead(userId) {
    return (await api.put('/notifications/read-all')).data;
  },
};

export default notificationService;
