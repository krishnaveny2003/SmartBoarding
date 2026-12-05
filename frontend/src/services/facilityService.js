import api from './api';

export const facilityService = {
  async getFacilities() {
    return (await api.get('/facilities')).data;
  },
};

export default facilityService;
