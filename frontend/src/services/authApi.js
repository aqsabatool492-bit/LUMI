import { api } from './api';

/** Auth endpoints — mirrors AuthController (/api/auth/**). */
export const authApi = {
  login: (email, password) => api.post('/auth/login', { email, password }),
  register: (payload) => api.post('/auth/register', payload),
  forgotPassword: (email) => api.post('/auth/forgot-password', { email }),
  resetPassword: (token, newPassword) =>
    api.post('/auth/reset-password', { token, newPassword }),
};

/** Current-user endpoints — mirrors UserController (/api/users/me). */
export const userApi = {
  me: () => api.get('/users/me'),
  updateProfile: (payload) => api.put('/users/me', payload),
  changePassword: (currentPassword, newPassword) =>
    api.post('/users/me/change-password', { currentPassword, newPassword }),
};

/** Public health endpoint — mirrors HealthController (/api/health). */
export const healthApi = {
  get: () => api.get('/health'),
};
