import { api } from './api';

/** Feedback endpoints — mirrors FeedbackController (/api/feedback). */
export const feedbackApi = {
  list: (params) => api.get('/feedback', params),
  create: (payload) => api.post('/feedback', payload),
  get: (feedbackId) => api.get(`/feedback/${feedbackId}`),
};

/** Admin feedback endpoints — mirrors AdminFeedbackController (/api/admin/feedback). */
export const adminFeedbackApi = {
  search: (params) => api.get('/admin/feedback', params),
  get: (feedbackId) => api.get(`/admin/feedback/${feedbackId}`),
  respond: (feedbackId, response, status) =>
    api.post(`/admin/feedback/${feedbackId}/respond`, { response, status }),
  stats: () => api.get('/admin/feedback/stats'),
};
