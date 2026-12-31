import { api } from './api';

/** Ticket endpoints — mirrors TicketController (/api/tickets). */
export const ticketApi = {
  list: (params) => api.get('/tickets', params),
  create: (payload) => api.post('/tickets', payload),
  get: (ticketId) => api.get(`/tickets/${ticketId}`),
  replies: (ticketId) => api.get(`/tickets/${ticketId}/replies`),
  reply: (ticketId, message) => api.post(`/tickets/${ticketId}/replies`, { message }),
};

/** Admin ticket endpoints — mirrors AdminTicketController (/api/admin/tickets). */
export const adminTicketApi = {
  search: (params) => api.get('/admin/tickets', params),
  get: (ticketId) => api.get(`/admin/tickets/${ticketId}`),
  replies: (ticketId) => api.get(`/admin/tickets/${ticketId}/replies`),
  updateStatus: (ticketId, status) =>
    api.patch(`/admin/tickets/${ticketId}/status`, { status }),
  assign: (ticketId, assigneeId) =>
    api.patch(`/admin/tickets/${ticketId}/assignee`, { assigneeId }),
  reply: (ticketId, message, internal) =>
    api.post(`/admin/tickets/${ticketId}/replies`, { message, internal: Boolean(internal) }),
};
