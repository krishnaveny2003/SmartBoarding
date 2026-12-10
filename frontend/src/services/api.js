// Centralized API Service Layer using Axios
import axios from 'axios';

export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081/api';
export const RATE_LIMIT_EVENT = 'stayhub:rate-limit';
export const RATE_LIMIT_BLOCKED_EVENT = 'stayhub:rate-limit-blocked';

const sensitiveRateLimitedPaths = [
  '/auth/login',
  '/auth/register/',
  '/auth/verify-otp',
  '/auth/resend-otp',
  '/auth/forgot-password',
  '/auth/reset-password',
  '/bookings',
  '/ai/chat',
];
const rateLimitBlockUntil = new Map();

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 25000,
});

let refreshPromise = null;
const authStorageKeys = ['stayhub_auth_user', 'stayhub_auth_token', 'stayhub_refresh_token'];
export const AUTH_SESSION_EXPIRED_EVENT = 'stayhub:auth-session-expired';
const nonRefreshablePaths = [
  '/auth/login',
  '/auth/register/',
  '/auth/verify-otp',
  '/auth/resend-otp',
  '/auth/forgot-password',
  '/auth/reset-password',
  '/auth/refresh',
  '/auth/logout',
  '/auth/admin-clearance',
  '/auth/admin-provision',
  '/payments/registration-checkout',
  '/payments/registration-status/',
];

const clearStoredSession = () => {
  authStorageKeys.forEach((key) => localStorage.removeItem(key));
  if (typeof window !== 'undefined') {
    window.dispatchEvent(new Event(AUTH_SESSION_EXPIRED_EVENT));
  }
};

api.interceptors.request.use(
  (config) => {
    const requestUrl = config.url || '';
    const blockUntil = sensitiveRateLimitedPaths
      .filter((path) => requestUrl.includes(path))
      .map((path) => rateLimitBlockUntil.get(path))
      .find((until) => typeof until === 'number' && Date.now() < until);
    if (blockUntil) {
      const seconds = Math.max(1, Math.ceil((blockUntil - Date.now()) / 1000));
      const error = new Error(`Too many requests. Please wait ${seconds} seconds before trying again.`);
      error.isRateLimited = true;
      error.retryAfterSeconds = seconds;
      return Promise.reject(error);
    }
    const isPublicRequest = nonRefreshablePaths.some((path) => requestUrl.includes(path));
    const token = isPublicRequest ? null : localStorage.getItem('stayhub_auth_token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    } else if (isPublicRequest && requestUrl !== '/auth/logout') {
      delete config.headers.Authorization;
    }
    // If request payload is FormData, remove Content-Type so Axios/browser sets boundary automatically
    if (config.data instanceof FormData) {
      delete config.headers['Content-Type'];
    }
    return config;
  },
  (error) => Promise.reject(error)
);

api.interceptors.response.use(
  (response) => {
    const body = response.data;
    if (body && typeof body === 'object' && typeof body.success === 'boolean' && 'data' in body) {
      response.data = body.data;
    }
    return response;
  },
  (error) => {
    if (error.response?.status === 429) {
      const headerValue = error.response.headers?.['retry-after'];
      const retryAfterSeconds = Number(
        error.response.data?.retryAfterSeconds ||
        (Array.isArray(headerValue) ? headerValue[0] : headerValue) ||
        30
      );
      const safeRetrySeconds = Number.isFinite(retryAfterSeconds)
        ? Math.max(1, retryAfterSeconds)
        : 30;
      const requestUrl = error.config?.url || '';
      const matchingPath = sensitiveRateLimitedPaths.find((path) => requestUrl.includes(path));
      if (matchingPath) {
        rateLimitBlockUntil.set(matchingPath, Date.now() + safeRetrySeconds * 1000);
      }
      error.isRateLimited = true;
      error.retryAfterSeconds = safeRetrySeconds;
      error.message = `Too many requests. Please wait ${safeRetrySeconds} seconds before trying again.`;
      if (typeof window !== 'undefined') {
        window.dispatchEvent(new CustomEvent(RATE_LIMIT_EVENT, {
          detail: { message: error.message, retryAfterSeconds: safeRetrySeconds },
        }));
      }
      return Promise.reject(error);
    }
    if (error.code === 'ECONNABORTED') {
      console.info(`[StayHuB API] Request to ${API_BASE_URL} timed out.`);
    } else if (!error.response || error.code === 'ERR_NETWORK') {
      console.info(`[StayHuB API] Backend service is not reachable at ${API_BASE_URL}.`);
    }
    const message = error.response?.data?.message;
    if (message) error.message = message;
    const responseBody = error.response?.data;
    if (responseBody?.data && typeof responseBody.data === 'object' && !Array.isArray(responseBody.data)) {
      error.fieldErrors = responseBody.data;
    } else if (responseBody?.fieldErrors && typeof responseBody.fieldErrors === 'object') {
      error.fieldErrors = responseBody.fieldErrors;
    }

    const requestUrl = error.config?.url || '';
    const isNonRefreshablePath = nonRefreshablePaths.some((path) => requestUrl.includes(path));
    if (error.response?.status === 401 && error.config && !error.config._refreshRetried && !isNonRefreshablePath) {
      const refreshToken = localStorage.getItem('stayhub_refresh_token');
      if (!refreshToken) {
        clearStoredSession();
        return Promise.reject(error);
      }

      error.config._refreshRetried = true;
      if (!refreshPromise) {
        refreshPromise = axios.post(`${API_BASE_URL}/auth/refresh`, { refreshToken }, { timeout: 25000 })
          .then((response) => {
            const body = response.data;
            const session = body && typeof body === 'object' && 'data' in body ? body.data : body;
            if (!session?.token || !session?.refreshToken || !session?.user) {
              throw new Error('The server returned an invalid refreshed session.');
            }
            localStorage.setItem('stayhub_auth_token', session.token);
            localStorage.setItem('stayhub_refresh_token', session.refreshToken);
            localStorage.setItem('stayhub_auth_user', JSON.stringify({
              ...session.user,
              role: session.user.role ? session.user.role.toLowerCase() : undefined,
            }));
            return session.token;
          })
          .catch((refreshError) => {
            clearStoredSession();
            throw refreshError;
          })
          .finally(() => {
            refreshPromise = null;
          });
      }

      return refreshPromise.then((token) => {
        error.config.headers = error.config.headers || {};
        error.config.headers.Authorization = `Bearer ${token}`;
        return api.request(error.config);
      });
    }

    return Promise.reject(error);
  }
);

export default api;
