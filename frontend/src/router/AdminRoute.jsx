import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';

/**
 * Requires ROLE_ADMIN. The backend enforces this too (/api/admin/** requires
 * ROLE_ADMIN); this guard only prevents a non-admin from seeing the admin UI.
 */
export default function AdminRoute() {
  const { isAdmin } = useAuth();
  if (!isAdmin) {
    return <Navigate to="/app" replace />;
  }
  return <Outlet />;
}
