import React, { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../AuthContext';
import useGuestLogin from '../hooks/useGuestLogin';
import { LIBRARY_PATH } from '../config';
import './LibraryHome.css';

const PersonIcon = () => (
  <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
    <circle cx="12" cy="8" r="4" />
    <path d="M4 21a8 8 0 0 1 16 0" />
  </svg>
);

function greetingPeriod(hour) {
  if (hour >= 5 && hour <= 11) return 'Morning';
  if (hour >= 12 && hour <= 17) return 'Afternoon';
  if (hour >= 18 && hour <= 22) return 'Evening';
  return 'Night';
}

function quoteIndex(date) {
  const dayOfYear = Math.floor(
    (Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()) -
      Date.UTC(date.getFullYear(), 0, 0)) /
      86400000
  );
  return dayOfYear % 4 + 1;
}

export default function LibraryHome({ onOpenAuth }) {
  const { t } = useTranslation();
  const { isAuthenticated, user } = useAuth();
  const guestLogin = useGuestLogin();
  const navigate = useNavigate();
  const videoRef = useRef(null);
  const [now, setNow] = useState(() => new Date());

  useEffect(() => {
    const timer = window.setInterval(() => setNow(new Date()), 60_000);
    return () => window.clearInterval(timer);
  }, []);

  useEffect(() => {
    const video = videoRef.current;
    if (!video) return undefined;
    video.muted = true;
    const play = () => {
      const attempt = video.play();
      if (attempt && typeof attempt.catch === 'function') attempt.catch(() => {});
    };
    const sync = () => {
      if (document.hidden) video.pause();
      else play();
    };
    play();
    document.addEventListener('visibilitychange', sync);
    return () => document.removeEventListener('visibilitychange', sync);
  }, []);

  const signedIn = isAuthenticated && Boolean(user?.username);
  const period = greetingPeriod(now.getHours());
  const greeting = signedIn
    ? t(`home.greeting${period}`, { name: user.username })
    : t(`home.greetingGuest${period}`);
  const headline = signedIn ? t('home.headline') : t('home.headlineGuest');
  const quote = t(`home.quote${quoteIndex(now)}`);
  const openAuth = onOpenAuth || (() => navigate(`${LIBRARY_PATH}/login`));

  return (
    <section className="library-home">
      <div className="library-home__glow" aria-hidden="true" />
      <div className="library-home__inner">
        <div className="library-home__top">
          <div className="library-home__video-frame">
            <video
              ref={videoRef}
              className="library-home__video"
              src={`${process.env.PUBLIC_URL || ''}/videos/welcome.mp4`}
              width={1280}
              height={720}
              autoPlay
              loop
              muted
              playsInline
              preload="auto"
              aria-hidden="true"
              tabIndex={-1}
            />
          </div>

          <div className="library-home__copy">
            <p className="library-home__greeting">{greeting}</p>
            <h1 className="library-home__headline">{headline}</h1>
            <p className="library-home__quote">{quote}</p>
          </div>
        </div>

        {!signedIn && (
          <div className="library-home__actions">
            <button type="button" className="library-home__login-btn" onClick={openAuth}>
              <PersonIcon />
              <span>{t('auth.loginAction')}</span>
            </button>
            <button type="button" className="library-home__guest-btn" onClick={guestLogin}>
              {t('home.browseGuest')}
            </button>
          </div>
        )}
      </div>
    </section>
  );
}
