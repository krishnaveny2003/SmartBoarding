import api from './api';

export const userService = {
  async getMyProfile() {
    return (await api.get('/users/me')).data;
  },

  async updateMyProfile(profile) {
    return (await api.patch('/users/me', profile)).data;
  },
};

export default userService;
