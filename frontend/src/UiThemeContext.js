import React, { createContext, useContext, useEffect, useState } from 'react';

export const UI_THEME_STORAGE_KEY = 'my-library-ui-theme';
export const UI_THEME_LIQUID = 'liquid';
export const UI_THEME_CLASSIC = 'classic';

export function getStoredUiTheme() {
  try {
    const stored = window.localStorage.getItem(UI_THEME_STORAGE_KEY);
    if (stored === UI_THEME_CLASSIC || stored === UI_THEME_LIQUID) {
      return stored;
    }
  } catch (_) {
    /* ignore storage access errors */
  }
  return UI_THEME_LIQUID;
}

export function applyUiTheme(theme) {
  const isClassic = theme === UI_THEME_CLASSIC;
  document.documentElement.classList.toggle('ui-classic', isClassic);
  document.body.classList.toggle('ui-classic', isClassic);
  document.documentElement.dataset.uiTheme = theme;
  document.body.dataset.uiTheme = theme;
}

const UiThemeContext = createContext({
  theme: UI_THEME_LIQUID,
  setTheme: () => {},
  toggleTheme: () => {},
});

export function UiThemeProvider({ children }) {
  const [theme, setThemeState] = useState(getStoredUiTheme);

  useEffect(() => {
    applyUiTheme(theme);
    try {
      window.localStorage.setItem(UI_THEME_STORAGE_KEY, theme);
    } catch (_) {
      /* ignore storage access errors */
    }
  }, [theme]);

  const setTheme = (nextTheme) => {
    if (nextTheme === UI_THEME_CLASSIC || nextTheme === UI_THEME_LIQUID) {
      setThemeState(nextTheme);
    }
  };

  const toggleTheme = () => {
    setThemeState((current) =>
      current === UI_THEME_CLASSIC ? UI_THEME_LIQUID : UI_THEME_CLASSIC
    );
  };

  return (
    <UiThemeContext.Provider value={{ theme, setTheme, toggleTheme }}>
      {children}
    </UiThemeContext.Provider>
  );
}

export function useUiTheme() {
  return useContext(UiThemeContext);
}
