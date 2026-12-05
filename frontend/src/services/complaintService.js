import api from './api';

export const complaintService = {
  async getComplaints(filters = {}) {
    return (await api.get('/complaints', { params: filters })).data;
  },

  async getMyComplaints() {
    return (await api.get('/complaints/my')).data;
  },

  async submitComplaint(complaintData) {
    return (await api.post('/complaints', complaintData)).data;
  },

  async updateComplaintStatus(complaintId, newStatus, resolutionNotes = '') {
    return (await api.put(`/complaints/${complaintId}/status`, {
      status: newStatus,
      resolutionNotes,
    })).data;
  },
};

export default complaintService;
