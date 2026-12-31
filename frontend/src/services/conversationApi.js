
import { api } from './api';

/** Conversation endpoints — mirrors ConversationController (/api/conversations). */
export const conversationApi = {
  list: (params) => api.get('/conversations', params),
  create: (title, domain = 'IT_SUPPORT') =>
    api.post('/conversations', { title, domain }),
  get: (conversationId) => api.get(`/conversations/${conversationId}`),
  rename: (conversationId, title) =>
    api.patch(`/conversations/${conversationId}/title`, { title }),
  setArchived: (conversationId, archived) =>
    api.patch(`/conversations/${conversationId}/archive`, null, { archived }),
  setSaved: (conversationId, saved) =>
    api.patch(`/conversations/${conversationId}/saved`, null, { saved }),
  rate: (conversationId, rating, comment) =>
    api.post(`/conversations/${conversationId}/rating`, { rating, comment }),
  remove: (conversationId) => api.delete(`/conversations/${conversationId}`),
  messages: (conversationId, params) =>
    api.get(`/conversations/${conversationId}/messages`, params),
  sendMessage: (conversationId, message) =>
    api.post(`/conversations/${conversationId}/messages`, { message }),
};
