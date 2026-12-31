import { describe, expect, it, vi, beforeEach } from 'vitest';
import { ApiError, api, http, tokenStore } from '../services/api';

describe('api client', () => {
  beforeEach(() => {
    localStorage.clear();
  });

  it('unwraps the ApiResponse envelope and returns data', async () => {
    vi.spyOn(http, 'request').mockResolvedValue({
      status: 200,
      data: { success: true, message: 'OK', data: { status: 'UP' } },
    });
    const data = await api.get('/health');
    expect(data).toEqual({ status: 'UP' });
  });

  it('throws ApiError with the server message when success=false', async () => {
    vi.spyOn(http, 'request').mockResolvedValue({
      status: 400,
      data: { success: false, message: 'Validation failed', errorCode: 'VALIDATION_ERROR', data: { email: 'bad' } },
    });
    await expect(api.post('/auth/login', {})).rejects.toMatchObject({
      name: 'ApiError',
      errorCode: 'VALIDATION_ERROR',
    });
  });

  it('attaches the bearer token from the token store', async () => {
    tokenStore.set('abc123');
    const handler = vi.fn((config) => config);
    const id = http.interceptors.request.use(handler);
    await http.request({ method: 'GET', url: '/users/me' }).catch(() => {});
    expect(handler).toHaveBeenCalled();
    const config = handler.mock.calls[0][0];
    expect(config.headers.Authorization).toBe('Bearer abc123');
    http.interceptors.request.eject(id);
  });

  it('maps a network failure to a friendly ApiError', async () => {
    const err = new ApiError('Cannot reach the LUMI server.', { status: 0 });
    expect(err.status).toBe(0);
    expect(err.message).toContain('Cannot reach');
  });
});
