import { describe, expect, it, vi, beforeEach } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import ProtectedRoute from '../router/ProtectedRoute';
import AdminRoute from '../router/AdminRoute';
import { AuthProvider } from '../contexts/AuthContext';
import { tokenStore } from '../services/api';

function renderWithAuth(initialPath, routes) {
  return render(
    <MemoryRouter initialEntries={[initialPath]}>
      <AuthProvider>
        <Routes>{routes}</Routes>
      </AuthProvider>
    </MemoryRouter>
  );
}

describe('route guards', () => {
  beforeEach(() => {
    localStorage.clear();
  });

  it('redirects an unauthenticated visitor to /login', () => {
    renderWithAuth('/', [
      <Route key="p" element={<ProtectedRoute />}>
        <Route path="/" element={<div>Secret</div>} />
      </Route>,
      <Route key="l" path="/login" element={<div>Login page</div>} />,
    ]);
    expect(screen.getByText('Login page')).toBeInTheDocument();
    expect(screen.queryByText('Secret')).not.toBeInTheDocument();
  });

  it('blocks a non-admin from the admin area', () => {
    tokenStore.set('token');
    tokenStore.setUser({ userId: 1, fullName: 'User', email: 'u@example.com', roles: ['USER'] });
    renderWithAuth('/admin', [
      <Route key="a" element={<AdminRoute />}>
        <Route path="/admin" element={<div>Admin only</div>} />
      </Route>,
      <Route key="h" path="/app" element={<div>User home</div>} />,
    ]);
    expect(screen.getByText('User home')).toBeInTheDocument();
    expect(screen.queryByText('Admin only')).not.toBeInTheDocument();
  });

  it('allows an admin into the admin area', () => {
    tokenStore.set('token');
    tokenStore.setUser({ userId: 2, fullName: 'Admin', email: 'a@example.com', roles: ['ADMIN'] });
    renderWithAuth('/admin', [
      <Route key="a" element={<AdminRoute />}>
        <Route path="/admin" element={<div>Admin only</div>} />
      </Route>,
    ]);
    expect(screen.getByText('Admin only')).toBeInTheDocument();
  });
});
