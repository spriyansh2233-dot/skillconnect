import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { authApi } from '../api/authApi';
import { TOKEN_STORAGE_KEY, USER_STORAGE_KEY } from '../api/httpClients';

const AuthContext = createContext(null);

function readStoredUser() {
  const rawUser = localStorage.getItem(USER_STORAGE_KEY);
  if (!rawUser) {
    return null;
  }
  try {
    return JSON.parse(rawUser);
  } catch {
    localStorage.removeItem(USER_STORAGE_KEY);
    return null;
  }
}

function saveAuthStorage(nextToken, nextUser) {
  localStorage.setItem(TOKEN_STORAGE_KEY, nextToken);
  localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(nextUser));
}

function clearAuthStorage() {
  localStorage.removeItem(TOKEN_STORAGE_KEY);
  localStorage.removeItem(USER_STORAGE_KEY);
}

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem(TOKEN_STORAGE_KEY));
  const [user, setUser] = useState(() => readStoredUser());
  const [initializing, setInitializing] = useState(() => Boolean(localStorage.getItem(TOKEN_STORAGE_KEY)));

  const applyAuthSession = useCallback((authData) => {
    saveAuthStorage(authData.token, authData.user);
    setToken(authData.token);
    setUser(authData.user);
  }, []);

  const clearSession = useCallback(() => {
    clearAuthStorage();
    setToken(null);
    setUser(null);
  }, []);

  useEffect(() => {
    const storedToken = localStorage.getItem(TOKEN_STORAGE_KEY);
    if (!storedToken) {
      setInitializing(false);
      return;
    }

    let cancelled = false;

    async function validateStoredSession() {
      try {
        const currentUser = await authApi.getCurrentUser();
        if (!cancelled) {
          localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(currentUser));
          setToken(storedToken);
          setUser(currentUser);
        }
      } catch (error) {
        if (!cancelled) {
          const status = error?.response?.status;
          // Clear session on unauthorized/expired token or when no cached user profile exists
          if (status === 401 || status === 403 || !readStoredUser()) {
            clearSession();
          }
        }
      } finally {
        if (!cancelled) {
          setInitializing(false);
        }
      }
    }

    validateStoredSession();

    return () => {
      cancelled = true;
    };
  }, [clearSession]);

  const login = useCallback(
    async (credentials) => {
      const data = await authApi.login(credentials);
      applyAuthSession(data);
      return data;
    },
    [applyAuthSession]
  );

  const register = useCallback(
    async (formData) => {
      const data = await authApi.register(formData);
      applyAuthSession(data);
      return data;
    },
    [applyAuthSession]
  );

  const logout = useCallback(() => {
    clearSession();
  }, [clearSession]);

  const value = useMemo(() => {
    const isAuthenticated = Boolean(token && user);
    return {
      user,
      token,
      initializing,
      isAuthenticated,
      isAdmin: isAuthenticated && user?.role === 'ADMIN',
      isStudent: isAuthenticated && user?.role === 'STUDENT',
      login,
      register,
      logout,
    };
  }, [user, token, initializing, login, register, logout]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider.');
  }
  return context;
}
