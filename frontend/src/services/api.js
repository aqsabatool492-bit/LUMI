import axios from 'axios';

/**
 * LUMI API client.
 *
 * The backend wraps every response in:
 *   { success, message, data, errorCode?, timestamp }
 * and returns errors with the same envelope. This module normalises both so
 * callers can rely on `data` and on a thrown ApiError with a safe message.
 */

const TOKEN_KEY = 'lumi.accessToken';
const USER_KEY = 'lumi.user';

export const tokenStore = {
  get: () => localStorage.getItem(TOKEN_KEY),
  set: (token) => localStorage.setItem(TOKEN_KEY, token),
  clear: () => {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
  },
  getUser: () => {
    try {
      const raw = localStorage.getItem(USER_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  },
  setUser: (user) => localStorage.setItem(USER_KEY, JSON.stringify(user)),
};

export class ApiError extends Error {
  constructor(message, { status = 0, errorCode = null, fieldErrors = null } = {}) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.errorCode = errorCode;
    this.fieldErrors = fieldErrors;
  }
}

const baseURL = import.meta.env.VITE_API_BASE_URL || '/api';

export const http = axios.create({
  baseURL,
  timeout: 20000,
  headers: { 'Content-Type': 'application/json' },
});

http.interceptors.request.use((config) => {
  const token = tokenStore.get();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// A single listener lets AuthContext react to an expired/invalid session.
let onUnauthorized = null;
export function setUnauthorizedHandler(handler) {
  onUnauthorized = handler;
}

http.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status ?? 0;
    const body = error.response?.data;

    if (status === 401 && onUnauthorized) {
      onUnauthorized();
    }

    // Validation errors carry a field map in `data`.
    const fieldErrors =
      body?.errorCode === 'VALIDATION_ERROR' && body?.data ? body.data : null;

    const message =
      body?.message ||
      (status === 0
        ? 'Cannot reach the LUMI server. Check your connection and try again.'
        : 'Something went wrong. Please try again.');

    return Promise.reject(
      new ApiError(message, {
        status,
        errorCode: body?.errorCode ?? null,
        fieldErrors,
      })
    );
  }
);

/** Unwraps the ApiResponse envelope and returns `data`. */
export async function request(config) {
  const response = await http.request(config);
  const body = response.data;
  if (body && typeof body === 'object' && 'success' in body) {
    if (!body.success) {
      throw new ApiError(body.message || 'Request failed', {
        status: response.status,
        errorCode: body.errorCode ?? null,
      });
    }
    return body.data;
  }
  return body;
}

export const api = {
  get: (url, params) => request({ method: 'GET', url, params }),
  post: (url, data) => request({ method: 'POST', url, data }),
  put: (url, data) => request({ method: 'PUT', url, data }),
  patch: (url, data, params) => request({ method: 'PATCH', url, data, params }),
  delete: (url) => request({ method: 'DELETE', url }),
};
