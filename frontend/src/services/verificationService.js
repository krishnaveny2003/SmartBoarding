import api from './api';

export const verificationService = {
  async getVerificationQueue() {
    return (await api.get('/verification/queue')).data;
  },

  async getVerificationByOwnerId(ownerId) {
    return (await api.get(`/verification/owner/${ownerId}`)).data;
  },

  async uploadVerificationDocument(file, folder = 'utility-bills') {
    const formData = new FormData();
    formData.append('file', file);
    if (folder) formData.append('folder', folder);
    return (await api.post('/verification/upload', formData)).data;
  },

  async submitVerification(verificationData) {
    return (await api.post('/verification/submit', verificationData)).data;
  },

  async getVerificationFile(fileId) {
    return (await api.get(`/verification/files/${fileId}`, { responseType: 'blob' })).data;
  },

  async reviewVerification(verificationId, action, reviewNotes) {
    return (await api.post(`/verification/${verificationId}/review`, { action, reviewNotes })).data;
  },
};

export default verificationService;
