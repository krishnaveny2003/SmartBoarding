import api from './api';

export const studentDashboardService = {
  async getDashboard() {
    return (await api.get('/student/dashboard')).data;
  },
};

export default studentDashboardService;
