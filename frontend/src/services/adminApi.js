import { api } from './api';

/** Admin analytics endpoints — mirrors AdminAnalyticsController (/api/admin). */
export const adminAnalyticsApi = {
  overview: () => api.get('/admin/analytics/overview'),
  ticketStats: () => api.get('/admin/analytics/tickets'),
  conversationStats: () => api.get('/admin/analytics/conversations'),
  auditLogs: (params) => api.get('/admin/audit-logs', params),
};

/** Admin user management — mirrors AdminUserController (/api/admin). */
export const adminUserApi = {
  search: (params) => api.get('/admin/users', params),
  get: (userId) => api.get(`/admin/users/${userId}`),
  setActive: (userId, active) =>
    api.patch(`/admin/users/${userId}/active`, { active }),
  assignRole: (userId, role) =>
    api.post(`/admin/users/${userId}/roles`, { role }),
  removeRole: (userId, role) =>
    api.delete(`/admin/users/${userId}/roles/${role}`),
  roles: () => api.get('/admin/roles'),
};

/** Admin Dialogflow management — mirrors AdminDialogflowController. */
export const adminDialogflowApi = {
  status: () => api.get('/admin/dialogflow/status'),
  intents: () => api.get('/admin/dialogflow/intents'),
  entities: () => api.get('/admin/dialogflow/entities'),
  settings: () => api.get('/admin/dialogflow/settings'),
  updateSettings: (payload) => api.put('/admin/dialogflow/settings', payload),
  testWebhook: (query) =>
    api.post('/admin/dialogflow/webhook/test', null, query ? { query } : undefined),
};

/** User notifications — mirrors NotificationController (/api/notifications). */
export const notificationApi = {
  list: (params) => api.get('/notifications', params),
  unread: () => api.get('/notifications/unread'),
  unreadCount: () => api.get('/notifications/unread/count'),
  markRead: (id) => api.patch(`/notifications/${id}/read`),
  markAllRead: () => api.patch('/notifications/read-all'),
  remove: (id) => api.delete(`/notifications/${id}`),
};
