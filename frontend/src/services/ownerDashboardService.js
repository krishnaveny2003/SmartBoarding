import api from './api';

export const ownerDashboardService = {
  async getDashboard() {
    return (await api.get('/owner/dashboard')).data;
  },
};

export default ownerDashboardService;
