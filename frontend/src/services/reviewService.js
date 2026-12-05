import api from './api';

export const reviewService = {
  async getReviews(propertyId = null) {
    return (await api.get('/reviews', { params: { propertyId } })).data;
  },

  async getMyReviews() {
    return (await api.get('/reviews/my')).data;
  },

  async getOwnerReviews() {
    return (await api.get('/reviews/owner')).data;
  },

  async submitReview(reviewData) {
    return (await api.post('/reviews', reviewData)).data;
  },

  async updateReview(reviewId, reviewData) {
    return (await api.put(`/reviews/${reviewId}`, reviewData)).data;
  },

  async deleteReview(reviewId) {
    return (await api.delete(`/reviews/${reviewId}`)).data;
  },
};

export default reviewService;
