import React, { useEffect, useRef, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../AuthContext';
import { LIBRARY_PATH } from '../config';
import { isLibraryHomePath } from '../UiThemeContext';
import './AuthSheet.css';

const MODE_LOGIN = 'login';
const MODE_REGISTER = 'register';

const CloseIcon = () => (
  <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" aria-hidden="true">
    <path d="M18 6L6 18M6 6l12 12" />
  </svg>
);

const WarningIcon = () => (
  <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
    <path d="M10.3 3.9L2.4 17.5A1.8 1.8 0 0 0 4 20.2h16a1.8 1.8 0 0 0 1.6-2.7L13.7 3.9a1.9 1.9 0 0 0-3.4 0z" />
    <path d="M12 9v4M12 17h.01" />
  </svg>
);

export default function AuthSheet({ open, onClose }) {
  const { t } = useTranslation();
  const { login, sessionExpired } = useAuth();
  const navigate = useNavigate();
  const { pathname } = useLocation();

  const [mode, setMode] = useState(MODE_LOGIN);
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [confirm, setConfirm] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const usernameRef = useRef(null);
  const wasOpenRef = useRef(false);

  useEffect(() => {
    if (open && !wasOpenRef.current) {
      setError('');
      setLoading(false);
      const timer = window.setTimeout(() => usernameRef.current?.focus(), 360);
      wasOpenRef.current = true;
      return () => window.clearTimeout(timer);
    }
    if (!open) wasOpenRef.current = false;
    return undefined;
  }, [open]);

  useEffect(() => {
    if (!open) return undefined;
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    return () => {
      document.body.style.overflow = previousOverflow;
    };
  }, [open]);

  useEffect(() => {
    if (!open) return undefined;
    const onKeyDown = (event) => {
      if (event.key === 'Escape' && !loading) onClose();
    };
    document.addEventListener('keydown', onKeyDown);
    return () => document.removeEventListener('keydown', onKeyDown);
  }, [open, loading, onClose]);

  const switchMode = (next) => {
    if (loading || next === mode) return;
    setMode(next);
    setError('');
  };

  const mismatch =
    mode === MODE_REGISTER && confirm.length > 0 && confirm !== password;
  const canSubmit =
    username.trim().length > 0 &&
    password.length > 0 &&
    (mode === MODE_LOGIN || (confirm.length > 0 && !mismatch));

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (loading || !canSubmit) return;
    setError('');
    setLoading(true);
    try {
      const endpoint = mode === MODE_LOGIN ? '/api/auth/login' : '/api/auth/register';
      const res = await fetch(endpoint, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username: username.trim(), password }),
      });
      let data = null;
      try {
        data = await res.json();
      } catch (_) {
        data = null;
      }
      if (!res.ok) throw new Error(data?.detail || t('auth.errorGeneric'));
      if (!data?.access_token) throw new Error(t('auth.errorGeneric'));

      login(data.access_token, {
        id: data.user_id,
        username: data.username,
        uuid: data.uuid,
        role: data.role,
      });
      setPassword('');
      setConfirm('');
      setError('');
      onClose();
      if (isLibraryHomePath(pathname)) navigate(`${LIBRARY_PATH}/books`);
    } catch (err) {
      setError(err?.message || t('auth.errorGeneric'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div
      className={`auth-sheet${open ? ' is-open' : ''}`}
      aria-hidden={!open}
    >
      <div
        className="auth-sheet__scrim"
        onClick={() => {
          if (!loading) onClose();
        }}
      />
      <div
        className="auth-sheet__panel"
        role="dialog"
        aria-modal="true"
        aria-labelledby="auth-sheet-title"
      >
        <div className="auth-sheet__handle" aria-hidden="true" />
        <div className="auth-sheet__head">
          <div className="auth-sheet__heading">
            <h2 id="auth-sheet-title" className="auth-sheet__title">
              {t('auth.sheetTitle')}
            </h2>
            <p className="auth-sheet__tagline">{t('auth.tagline')}</p>
          </div>
          <button
            type="button"
            className="auth-sheet__close"
            onClick={() => {
              if (!loading) onClose();
            }}
            disabled={loading}
            aria-label={t('auth.close')}
          >
            <CloseIcon />
          </button>
        </div>

        <div className="auth-sheet__seg" role="group" aria-label={t('auth.sheetTitle')}>
          <span
            className={`auth-sheet__seg-thumb${mode === MODE_REGISTER ? ' is-register' : ''}`}
            aria-hidden="true"
          />
          <button
            type="button"
            className={`auth-sheet__seg-btn${mode === MODE_LOGIN ? ' is-active' : ''}`}
            onClick={() => switchMode(MODE_LOGIN)}
            aria-pressed={mode === MODE_LOGIN}
            disabled={loading}
          >
            {t('auth.loginTab')}
          </button>
          <button
            type="button"
            className={`auth-sheet__seg-btn${mode === MODE_REGISTER ? ' is-active' : ''}`}
            onClick={() => switchMode(MODE_REGISTER)}
            aria-pressed={mode === MODE_REGISTER}
            disabled={loading}
          >
            {t('auth.registerTab')}
          </button>
        </div>

        {sessionExpired && (
          <div className="auth-sheet__notice auth-sheet__notice--expired" role="status">
            <WarningIcon />
            <span>{t('auth.expired')}</span>
          </div>
        )}

        {error && (
          <div className="auth-sheet__notice auth-sheet__notice--error" role="alert">
            <WarningIcon />
            <span>{error}</span>
          </div>
        )}

        <form className="auth-sheet__form" onSubmit={handleSubmit} noValidate>
          <div className="auth-sheet__field">
            <label className="auth-sheet__label" htmlFor="auth-sheet-username">
              {t('auth.username')}
            </label>
            <input
              id="auth-sheet-username"
              ref={usernameRef}
              className="auth-sheet__input"
              type="text"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              autoComplete="username"
              disabled={loading}
              required
            />
          </div>

          <div className="auth-sheet__field">
            <label className="auth-sheet__label" htmlFor="auth-sheet-password">
              {t('auth.password')}
            </label>
            <div className="auth-sheet__input-wrap">
              <input
                id="auth-sheet-password"
                className="auth-sheet__input auth-sheet__input--password"
                type={showPassword ? 'text' : 'password'}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                autoComplete={mode === MODE_LOGIN ? 'current-password' : 'new-password'}
                disabled={loading}
                required
              />
              <button
                type="button"
                className="auth-sheet__peek"
                onClick={() => setShowPassword((visible) => !visible)}
                aria-label={showPassword ? t('auth.hidePassword') : t('auth.showPassword')}
                disabled={loading}
              >
                {showPassword ? t('auth.hidePassword') : t('auth.showPassword')}
              </button>
            </div>
          </div>

          {mode === MODE_REGISTER && (
            <div className="auth-sheet__field auth-sheet__field--enter">
              <label className="auth-sheet__label" htmlFor="auth-sheet-confirm">
                {t('auth.confirmPassword')}
              </label>
              <input
                id="auth-sheet-confirm"
                className={`auth-sheet__input${mismatch ? ' is-invalid' : ''}`}
                type={showPassword ? 'text' : 'password'}
                value={confirm}
                onChange={(e) => setConfirm(e.target.value)}
                autoComplete="new-password"
                aria-invalid={mismatch}
                aria-describedby={mismatch ? 'auth-sheet-confirm-hint' : undefined}
                disabled={loading}
                required
              />
              {mismatch && (
                <p id="auth-sheet-confirm-hint" className="auth-sheet__hint">
                  {t('auth.passwordMismatch')}
                </p>
              )}
            </div>
          )}

          <button
            type="submit"
            className="auth-sheet__submit"
            disabled={loading || !canSubmit}
          >
            {loading && <span className="auth-sheet__spinner" aria-hidden="true" />}
            <span>
              {loading
                ? t('common.loading')
                : mode === MODE_LOGIN
                  ? t('auth.loginAction')
                  : t('auth.registerAction')}
            </span>
          </button>
        </form>
      </div>
    </div>
  );
}
