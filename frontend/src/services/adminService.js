import api from './api';

export const adminService = {
  async getDashboardMetrics() {
    const data = (await api.get('/admin/metrics')).data;
    if (!data?.kpis || !data?.bookingTrends) {
      throw new Error('The admin metrics response is incomplete.');
    }
    return data;
  },

  async getStudents(filters = {}) {
    return (await api.get('/admin/students', { params: filters })).data;
  },

  async toggleStudentStatus(studentId, newStatus, reason = '') {
    return (await api.put(`/admin/students/${studentId}/status`, { status: newStatus, reason })).data;
  },

  async getOwners(filters = {}) {
    return (await api.get('/admin/owners', { params: filters })).data;
  },

  async toggleOwnerStatus(ownerId, newStatus, reason = '', suspensionDays = null) {
    return (await api.put(`/admin/owners/${ownerId}/status`, {
      status: newStatus,
      reason,
      suspensionDays,
    })).data;
  },

  async getProperties(filters = {}) {
    return (await api.get('/admin/properties', { params: filters })).data;
  },

  async getPropertyDetails(propertyId) {
    return (await api.get(`/admin/properties/${propertyId}`)).data;
  },

  async approveProperty(propertyId) {
    return (await api.post(`/admin/properties/${propertyId}/approve`)).data;
  },

  async rejectProperty(propertyId, reason) {
    return (await api.post(`/admin/properties/${propertyId}/reject`, { reason })).data;
  },

  async togglePropertyListing(propertyId, newStatus, reason = '') {
    return (await api.put(`/admin/properties/${propertyId}/status`, { status: newStatus, reason })).data;
  },

  async getAuditLogs() {
    return (await api.get('/admin/audit-logs')).data;
  },

};

export default adminService;
