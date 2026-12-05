import api from './api';

export const bookingService = {
  async getBookings(filters = {}) {
    return (await api.get('/bookings')).data;
  },

  async getAllBookings() {
    return this.getBookings();
  },

  async getBookingById(id) {
    return (await api.get(`/bookings/${id}`)).data;
  },

  async createBookingRequest(bookingData) {
    return (await api.post('/bookings', bookingData)).data;
  },

  async acceptBooking(bookingId) {
    return (await api.put(`/bookings/${bookingId}/accept`)).data;
  },

  async rejectBooking(bookingId, rejectionReason) {
    return (await api.put(`/bookings/${bookingId}/reject`, { reason: rejectionReason })).data;
  },

  async confirmBooking(bookingId, txnRef, paymentOption) {
    return (await api.put(`/bookings/${bookingId}/confirm`, { txnRef, paymentOption })).data;
  },

  async completeBooking(bookingId) {
    return (await api.put(`/bookings/${bookingId}/complete`)).data;
  },

  async cancelBooking(bookingId, cancellationReason) {
    return (await api.put(`/bookings/${bookingId}/cancel`, { reason: cancellationReason })).data;
  },
};

export default bookingService;
