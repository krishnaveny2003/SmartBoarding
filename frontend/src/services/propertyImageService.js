import api from './api';

export const propertyImageService = {
  async getPropertyImages(propertyId) {
    return (await api.get(`/properties/${propertyId}/images`)).data;
  },

  async uploadImages(propertyId, files) {
    const formData = new FormData();
    files.forEach((file) => formData.append('files', file));
    return (await api.post(`/properties/${propertyId}/images`, formData)).data;
  },

  async deleteImage(propertyId, imageId) {
    await api.delete(`/properties/${propertyId}/images/${imageId}`);
    return true;
  },

  async setPrimary(propertyId, imageId) {
    return (await api.patch(`/properties/${propertyId}/images/${imageId}/primary`)).data;
  },

  async updateOrder(propertyId, imageIds) {
    return (await api.put(`/properties/${propertyId}/images/order`, { imageIds })).data;
  },
};

export default propertyImageService;
