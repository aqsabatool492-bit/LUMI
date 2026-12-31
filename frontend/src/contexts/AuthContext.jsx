import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { setUnauthorizedHandler, tokenStore } from '../services/api';
import { authApi, userApi } from '../services/authApi';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => tokenStore.getUser());
  const [token, setToken] = useState(() => tokenStore.get());
  const [initialising, setInitialising] = useState(Boolean(tokenStore.get()));

  const logout = useCallback(() => {
    tokenStore.clear();
    setToken(null);
    setUser(null);
  }, []);

  // If the API ever answers 401, drop the session.
  useEffect(() => {
    setUnauthorizedHandler(() => logout());
    return () => setUnauthorizedHandler(null);
  }, [logout]);

  // On first load, verify a stored token against /users/me.
  useEffect(() => {
    let cancelled = false;
    if (!tokenStore.get()) {
      setInitialising(false);
      return undefined;
    }
    (async () => {
      try {
        const me = await userApi.me();
        if (!cancelled) {
          setUser(me);
          tokenStore.setUser(me);
        }
      } catch {
        if (!cancelled) logout();
      } finally {
        if (!cancelled) setInitialising(false);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [logout]);

  const applySession = useCallback((authResponse) => {
    tokenStore.set(authResponse.accessToken);
    tokenStore.setUser(authResponse.user);
    setToken(authResponse.accessToken);
    setUser(authResponse.user);
    return authResponse.user;
  }, []);

  const login = useCallback(
    async (email, password) => {
      const auth = await authApi.login(email, password);
      return applySession(auth);
    },
    [applySession]
  );

  const register = useCallback(
    async (payload) => {
      const auth = await authApi.register(payload);
      return applySession(auth);
    },
    [applySession]
  );

  const refreshProfile = useCallback(async () => {
    const me = await userApi.me();
    setUser(me);
    tokenStore.setUser(me);
    return me;
  }, []);

  const value = useMemo(() => {
    const roles = user?.roles ?? [];
    return {
      user,
      token,
      initialising,
      isAuthenticated: Boolean(token && user),
      isAdmin: roles.includes('ADMIN'),
      roles,
      login,
      register,
      logout,
      refreshProfile,
    };
  }, [user, token, initialising, login, register, logout, refreshProfile]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
