import api from './api';

export const comparisonService = {
  async getComparison() {
    return (await api.get('/comparison')).data;
  },

  async addProperty(propertyId) {
    return (await api.post('/comparison', { propertyId })).data;
  },

  async removeProperty(propertyId) {
    return (await api.delete(`/comparison/${propertyId}`)).data;
  },

  async clearComparison() {
    await api.delete('/comparison');
  },
};

export default comparisonService;
