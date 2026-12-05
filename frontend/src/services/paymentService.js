import api from './api';

export const paymentService = {
  async createRegistrationCheckout(email, password) {
    return (await api.post('/payments/registration-checkout', { email, password })).data;
  },

  async getRegistrationPaymentStatus(sessionId) {
    return (await api.get(`/payments/registration-status/${encodeURIComponent(sessionId)}`)).data;
  },

  async getPayments(filters = {}) {
    return (await api.get('/payments')).data;
  },

  async getReceipt(paymentId) {
    return (await api.get(`/payments/${encodeURIComponent(paymentId)}/receipt`)).data;
  },

  async getAllPayments() {
    return this.getPayments();
  },

  async processSandboxPayment(paymentRequest) {
    return (await api.post('/payments/process', {
      bookingId: paymentRequest.bookingId,
    })).data;
  },

  async createBookingHoldingFeeCheckout(bookingId) {
    return (await api.post('/payments/booking-holding-checkout', { bookingId })).data;
  },

  async verifyBookingHoldingFeePayment(sessionId) {
    return (await api.get(`/payments/booking-holding-status/${encodeURIComponent(sessionId)}`)).data;
  },

  async verifyBookingFinalPayment(bookingId) {
    return (await api.get(`/payments/booking-final-status/${encodeURIComponent(bookingId)}`)).data;
  },
};

export default paymentService;
