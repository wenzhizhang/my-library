import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import axios from 'axios';

const AuthContext = createContext(null);
const TOKEN_KEY = 'my_library_token';
const USER_KEY = 'my_library_user';
const GUEST_KEY = 'my_library_guest';
const SESSION_EXPIRED_EVENT = 'my-library-session-expired';

function readCachedUser() {
  try {
    const raw = localStorage.getItem(USER_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw);
    return parsed && typeof parsed === 'object' ? parsed : null;
  } catch (_) {
    return null;
  }
}

function cacheUser(nextUser) {
  try {
    if (nextUser) localStorage.setItem(USER_KEY, JSON.stringify(nextUser));
    else localStorage.removeItem(USER_KEY);
  } catch (_) {
    /* ignore storage access errors */
  }
}

axios.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem(TOKEN_KEY);
    if (token) config.headers.Authorization = `Bearer ${token}`;
    return config;
  },
  (error) => Promise.reject(error)
);

// A protected call answered with 401 means the stored token is no longer accepted.
// Login/register 401s are just wrong credentials, not an expired session.
axios.interceptors.response.use(
  (response) => response,
  (error) => {
    const url = error?.config?.url || '';
    const isAuthAttempt = /\/api\/auth\/(login|register)/.test(url);
    if (
      error?.response?.status === 401 &&
      !isAuthAttempt &&
      localStorage.getItem(TOKEN_KEY)
    ) {
      localStorage.removeItem(TOKEN_KEY);
      window.dispatchEvent(new Event(SESSION_EXPIRED_EVENT));
    }
    return Promise.reject(error);
  }
);

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem(TOKEN_KEY));
  const [user, setUser] = useState(readCachedUser);
  const [sessionExpired, setSessionExpired] = useState(false);
  const [isGuest, setIsGuest] = useState(() => localStorage.getItem(GUEST_KEY) === '1');

  const exitGuest = useCallback(() => {
    localStorage.removeItem(GUEST_KEY);
    setIsGuest(false);
  }, []);

  const resetSession = useCallback((expired = false) => {
    localStorage.removeItem(TOKEN_KEY);
    cacheUser(null);
    setToken(null);
    setUser(null);
    setSessionExpired(expired);
  }, []);

  useEffect(() => {
    const onExpired = () => resetSession(true);
    window.addEventListener(SESSION_EXPIRED_EVENT, onExpired);
    return () => window.removeEventListener(SESSION_EXPIRED_EVENT, onExpired);
  }, [resetSession]);

  useEffect(() => {
    if (!token) {
      localStorage.removeItem(TOKEN_KEY);
      cacheUser(null);
      setUser(null);
      return undefined;
    }
    // An account session always wins over an earlier guest session.
    exitGuest();
    localStorage.setItem(TOKEN_KEY, token);
    let cancelled = false;
    fetch('/api/auth/me', {
      headers: { Authorization: `Bearer ${token}` },
    })
      .then((r) => {
        if (r.status === 401 || r.status === 404) {
          if (!cancelled) resetSession(true);
          return null;
        }
        return r.ok ? r.json() : null;
      })
      .then((data) => {
        if (!cancelled && data) {
          setUser(data);
          cacheUser(data);
        }
      })
      .catch(() => {});
    return () => {
      cancelled = true;
    };
  }, [token, exitGuest, resetSession]);

  const login = (accessToken, userData) => {
    exitGuest();
    localStorage.setItem(TOKEN_KEY, accessToken);
    cacheUser(userData);
    setSessionExpired(false);
    setToken(accessToken);
    setUser(userData);
  };

  const enterGuest = () => {
    localStorage.setItem(GUEST_KEY, '1');
    setIsGuest(true);
  };

  const logout = () => {
    exitGuest();
    resetSession(false);
  };

  const isAdmin = user?.role === 'owner' || user?.role === 'admin';
  const isOwner = user?.role === 'owner';

  return (
    <AuthContext.Provider
      value={{
        token,
        user,
        login,
        logout,
        enterGuest,
        isGuest,
        isAuthenticated: !!token,
        sessionExpired,
        isAdmin,
        isOwner,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
}
