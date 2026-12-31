import { api } from './api';

/** User-facing catalogue endpoints — mirrors CatalogueController (/api/catalogue). */
export const catalogueApi = {
  categories: () => api.get('/catalogue/categories'),
  services: (params) => api.get('/catalogue/services', params),
  featured: () => api.get('/catalogue/services/featured'),
  byCategory: (categoryId) => api.get(`/catalogue/services/category/${categoryId}`),
  bySlug: (slug) => api.get(`/catalogue/services/${slug}`),
  serviceFaqs: (serviceId) => api.get(`/catalogue/services/${serviceId}/faqs`),
  faqs: () => api.get('/catalogue/faqs'),
};

/** Admin catalogue endpoints — mirrors AdminCatalogueController (/api/admin/catalogue). */
export const adminCatalogueApi = {
  categories: () => api.get('/admin/catalogue/categories'),
  createCategory: (payload) => api.post('/admin/catalogue/categories', payload),
  updateCategory: (id, payload) => api.put(`/admin/catalogue/categories/${id}`, payload),
  deleteCategory: (id) => api.delete(`/admin/catalogue/categories/${id}`),

  services: () => api.get('/admin/catalogue/services'),
  createService: (payload) => api.post('/admin/catalogue/services', payload),
  updateService: (id, payload) => api.put(`/admin/catalogue/services/${id}`, payload),
  publishService: (id, published) =>
    api.patch(`/admin/catalogue/services/${id}/publish`, { published }),
  deleteService: (id) => api.delete(`/admin/catalogue/services/${id}`),

  faqs: (serviceId) =>
    api.get('/admin/catalogue/faqs', serviceId ? { serviceId } : undefined),
  createFaq: (payload) => api.post('/admin/catalogue/faqs', payload),
  updateFaq: (id, payload) => api.put(`/admin/catalogue/faqs/${id}`, payload),
  publishFaq: (id, published) =>
    api.patch(`/admin/catalogue/faqs/${id}/publish`, { published }),
  deleteFaq: (id) => api.delete(`/admin/catalogue/faqs/${id}`),
};

/** Admin announcement endpoints — mirrors AdminAnnouncementController. */
export const adminAnnouncementApi = {
  list: () => api.get('/admin/announcements'),
  create: (payload) => api.post('/admin/announcements', payload),
  update: (id, payload) => api.put(`/admin/announcements/${id}`, payload),
  publish: (id, published) =>
    api.patch(`/admin/announcements/${id}/publish`, { published }),
  remove: (id) => api.delete(`/admin/announcements/${id}`),
};
