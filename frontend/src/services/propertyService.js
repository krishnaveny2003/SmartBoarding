import api from './api';

export const propertyService = {
  async getProperties(filters = {}) {
    const params = {
      ...filters,
      ...(Array.isArray(filters.amenities) ? { amenities: filters.amenities.join(',') } : {}),
    };
    return (await api.get('/properties', { params })).data;
  },

  async searchProperties(filters = {}) {
    const params = {
      ...filters,
      ...(Array.isArray(filters.amenities) ? { amenities: filters.amenities.join(',') } : {}),
    };
    return (await api.get('/properties/search', { params })).data;
  },

  async getPropertyById(id) {
    return (await api.get(`/properties/${id}`)).data;
  },

  async createProperty(propertyData) {
    return (await api.post('/properties', propertyData)).data;
  },

  async updateProperty(id, updateData) {
    return (await api.put(`/properties/${id}`, updateData)).data;
  },

  async deleteProperty(id) {
    await api.delete(`/properties/${id}`);
    return true;
  },

  async toggleListingStatus(id, newStatus) {
    return this.updateProperty(id, { status: newStatus });
  },

  async getFavorites() {
    return (await api.get('/favorites')).data;
  },

  async getFavoriteProperties() {
    return (await api.get('/favorites/properties')).data;
  },

  async toggleFavorite(propertyId, isFavorite) {
    if (isFavorite) {
      await api.delete(`/favorites/${propertyId}`);
    } else {
      await api.post('/favorites', { propertyId });
    }
    return (await api.get('/favorites')).data;
  },
};

export default propertyService;
