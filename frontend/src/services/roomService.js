import api from './api';

export const roomService = {
  getPropertyRooms: async (propertyId, availability = {}) => {
    const response = await api.get(`/properties/${propertyId}/rooms`, {
      params: availability,
    });
    return response.data;
  },

  uploadRoomImages: async (roomId, files, onProgress) => {
    const formData = new FormData();
    files.forEach((file) => formData.append('files', file));
    return (await api.post(`/rooms/${roomId}/images`, formData, {
      onUploadProgress: (event) => {
        if (event.total) onProgress?.(Math.round((event.loaded * 100) / event.total));
      },
    })).data;
  },

  deleteRoomImage: async (roomId, imageId) => {
    await api.delete(`/rooms/${roomId}/images/${imageId}`);
  },

  createPropertyRoom: async (propertyId, roomData) => {
    const response = await api.post(`/properties/${propertyId}/rooms`, roomData);
    return response.data;
  },

  getRoom: async (roomId) => {
    const response = await api.get(`/rooms/${roomId}`);
    return response.data;
  },

  updateManagedRoom: async (roomId, roomData) => {
    const response = await api.put(`/rooms/${roomId}`, roomData);
    return response.data;
  },

  deleteManagedRoom: async (roomId) => {
    await api.delete(`/rooms/${roomId}`);
  },

  activateManagedRoom: async (roomId) => {
    const response = await api.patch(`/rooms/${roomId}/activate`);
    return response.data;
  },

  deactivateManagedRoom: async (roomId) => {
    const response = await api.patch(`/rooms/${roomId}/deactivate`);
    return response.data;
  },

  getAllRooms: async () => {
    const response = await api.get('/rooms');
    return response.data;
  },

  getRoomById: async (id) => {
    const response = await api.get(`/rooms/${id}`);
    return response.data;
  },

  getRoomByNumber: async (roomNumber) => {
    const response = await api.get(`/rooms/number/${roomNumber}`);
    return response.data;
  },

  addRoom: async (roomData) => {
    const response = await api.post('/rooms', roomData);
    return response.data;
  },

  updateRoom: async (id, roomData) => {
    const response = await api.put(`/rooms/${id}`, roomData);
    return response.data;
  },

  deleteRoom: async (id) => {
    const response = await api.delete(`/rooms/${id}`);
    return response.data;
  },

  getAvailableRooms: async () => {
    const response = await api.get('/rooms/available');
    return response.data;
  },

  getRoomsByType: async (type) => {
    const response = await api.get(`/rooms/type/${type}`);
    return response.data;
  },

  updateRoomStatus: async (id, status) => {
    const response = await api.patch(`/rooms/${id}/status?status=${status}`);
    return response.data;
  }
};

export default roomService;
