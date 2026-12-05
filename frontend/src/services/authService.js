import api from './api';

const AUTH_USER_KEY = 'stayhub_auth_user';
const AUTH_TOKEN_KEY = 'stayhub_auth_token';
const AUTH_REFRESH_TOKEN_KEY = 'stayhub_refresh_token';

const normalizeUser = (user) => {
  if (!user || typeof user !== 'object') {
    throw new Error('The server returned an invalid user response.');
  }
  return {
    ...user,
    role: user.role ? user.role.toLowerCase() : undefined,
  };
};

const saveSession = (session) => {
  if (!session?.token || !session?.refreshToken || !session?.user) {
    throw new Error('The server did not return a valid authenticated session.');
  }
  const user = normalizeUser(session.user);
  localStorage.setItem(AUTH_TOKEN_KEY, session.token);
  localStorage.setItem(AUTH_REFRESH_TOKEN_KEY, session.refreshToken);
  localStorage.setItem(AUTH_USER_KEY, JSON.stringify(user));
  return user;
};

const saveRegistration = (response) => {
  if (!response?.user) {
    throw new Error('The server did not return the registered user.');
  }
  return normalizeUser(response.user);
};

export const authService = {
  getCurrentUser() {
    try {
      if (!localStorage.getItem(AUTH_TOKEN_KEY)) {
        localStorage.removeItem(AUTH_USER_KEY);
        localStorage.removeItem(AUTH_REFRESH_TOKEN_KEY);
        return null;
      }
      const raw = localStorage.getItem(AUTH_USER_KEY);
      return raw ? normalizeUser(JSON.parse(raw)) : null;
    } catch {
      localStorage.removeItem(AUTH_USER_KEY);
      localStorage.removeItem(AUTH_TOKEN_KEY);
      localStorage.removeItem(AUTH_REFRESH_TOKEN_KEY);
      return null;
    }
  },

  isAuthenticated() {
    return !!localStorage.getItem(AUTH_TOKEN_KEY) && !!this.getCurrentUser();
  },

  updateStoredUser(user) {
    const normalized = normalizeUser(user);
    localStorage.setItem(AUTH_USER_KEY, JSON.stringify(normalized));
    return normalized;
  },

  async login(email, password) {
    const response = await api.post('/auth/login', { email, password });
    return saveSession(response.data);
  },

  async registerStudent(studentData) {
    const response = await api.post('/auth/register/student', studentData);
    return saveRegistration(response.data);
  },

  async registerOwner(ownerData) {
    const response = await api.post('/auth/register/owner', ownerData);
    return saveRegistration(response.data);
  },

  async verifyOtp(email, otp) {
    return (await api.post('/auth/verify-otp', { email, otp })).data;
  },

  async refreshSession() {
    const refreshToken = localStorage.getItem(AUTH_REFRESH_TOKEN_KEY);
    if (!refreshToken) {
      throw new Error('No refresh token is available.');
    }
    return saveSession((await api.post('/auth/refresh', { refreshToken })).data);
  },

  async activateVerifiedSession(session) {
    return saveSession(session);
  },

  async resendOtp(email) {
    return (await api.post('/auth/resend-otp', { email })).data;
  },

  async forgotPassword(email) {
    return (await api.post('/auth/forgot-password', { email })).data;
  },

  async resetPassword(email, otp, newPassword) {
    return (await api.post('/auth/reset-password', { email, otp, newPassword })).data;
  },

  async logout() {
    const accessToken = localStorage.getItem(AUTH_TOKEN_KEY);
    const refreshToken = localStorage.getItem(AUTH_REFRESH_TOKEN_KEY);
    localStorage.removeItem(AUTH_USER_KEY);
    localStorage.removeItem(AUTH_TOKEN_KEY);
    localStorage.removeItem(AUTH_REFRESH_TOKEN_KEY);

    if (!accessToken) return;

    void api.post('/auth/logout', refreshToken ? { refreshToken } : undefined, {
      headers: { Authorization: `Bearer ${accessToken}` },
      timeout: 35000,
    }).catch((error) => {
      console.warn(
        '[StayHuB Auth] Server-side logout could not be confirmed; the local session was cleared.',
        error.message,
      );
    });
  },
};

export default authService;
