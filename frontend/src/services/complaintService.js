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

  async acknowledgeComplaint(complaintId) {
    return (await api.put(`/complaints/${complaintId}/acknowledge`)).data;
  },

  async startProcessing(complaintId, notes = '') {
    return (await api.put(`/complaints/${complaintId}/processing`, {
      status: 'Processing',
      resolutionNotes: notes,
    })).data;
  },

  async submitResolution(complaintId, resolutionNotes) {
    return (await api.put(`/complaints/${complaintId}/resolution`, {
      status: 'Resolution Submitted',
      resolutionNotes,
    })).data;
  },

  async submitFeedback(complaintId, resolved, notes = '') {
    return (await api.post(`/complaints/${complaintId}/feedback`, { resolved, notes })).data;
  },

  async approveResolution(complaintId, notes) {
    return (await api.post(`/complaints/${complaintId}/approve`, {
      status: 'Completed',
      resolutionNotes: notes,
    })).data;
  },

  async rejectResolution(complaintId, reason) {
    return (await api.post(`/complaints/${complaintId}/reject`, {
      status: 'Rejected',
      resolutionNotes: reason,
    })).data;
  },

  async reopenComplaint(complaintId, reason = '') {
    return (await api.post(`/complaints/${complaintId}/reopen`, {
      status: 'Reopened',
      resolutionNotes: reason,
    })).data;
  },

  async uploadEvidence(complaintId, file) {
    const formData = new FormData();
    formData.append('file', file);
    return (await api.post(`/complaints/${complaintId}/evidence`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })).data;
  },

  async submitWarningExplanation(explanation) {
    return (await api.post('/owner/complaints/warning-explanation', { explanation })).data;
  },

  async downloadEvidence(complaintId, objectPath) {
    return (await api.get(`/complaints/${complaintId}/evidence`, {
      params: { path: objectPath },
      responseType: 'blob',
    })).data;
  },
};

export default complaintService;
