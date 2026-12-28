import { createContext, useCallback, useEffect, useMemo, useState } from 'react';
import { registerUnauthorizedHandler } from '../services/api';
import { fetchCurrentUser, loginUser, registerUser } from '../services/authService';
import { clearStoredToken, getStoredToken, setStoredToken } from '../utils/authStorage';

export const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [isInitializing, setIsInitializing] = useState(true);
  const [authNotice, setAuthNotice] = useState('');

  const clearSession = useCallback((notice = '') => {
    clearStoredToken();
    setUser(null);
    if (notice) {
      setAuthNotice(notice);
    }
  }, []);

  useEffect(() => {
    registerUnauthorizedHandler(() => {
      clearSession('Your session has expired. Please sign in again.');
    });

    return () => {
      registerUnauthorizedHandler(null);
    };
  }, [clearSession]);

  useEffect(() => {
    let isMounted = true;

    async function initializeAuth() {
      const token = getStoredToken();
      if (!token) {
        if (isMounted) {
          setIsInitializing(false);
        }
        return;
      }

      try {
        const currentUser = await fetchCurrentUser();
        if (isMounted) {
          setUser(currentUser);
          setAuthNotice('');
        }
      } catch {
        if (isMounted) {
          clearStoredToken();
          setUser(null);
        }
      } finally {
        if (isMounted) {
          setIsInitializing(false);
        }
      }
    }

    initializeAuth();

    return () => {
      isMounted = false;
    };
  }, []);

  const login = useCallback(async ({ email, password }) => {
    const authResponse = await loginUser({ email, password });
    if (!authResponse?.token || !authResponse?.user) {
      throw new Error('Unexpected authentication response from server.');
    }
    setStoredToken(authResponse.token);
    setUser(authResponse.user);
    setAuthNotice('');
    return authResponse.user;
  }, []);

  const register = useCallback(async ({ name, email, password }) => {
    return registerUser({ name, email, password });
  }, []);

  const logout = useCallback(() => {
    clearSession('');
  }, [clearSession]);

  const clearAuthNotice = useCallback(() => {
    setAuthNotice('');
  }, []);

  const value = useMemo(
    () => ({
      user,
      isAuthenticated: Boolean(user),
      isInitializing,
      authNotice,
      clearAuthNotice,
      login,
      register,
      logout,
    }),
    [user, isInitializing, authNotice, clearAuthNotice, login, register, logout]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
