import React from 'react';
import {
  useUiTheme,
  UI_THEME_LIQUID,
  UI_THEME_CLASSIC,
} from '../UiThemeContext';

function UiThemeSwitcher({ className = '' }) {
  const { theme, setTheme } = useUiTheme();

  return (
    <div
      className={`ui-theme-switcher${className ? ` ${className}` : ''}`}
      role="group"
      aria-label="UI style"
    >
      <button
        type="button"
        className={`ui-theme-switcher__option${theme === UI_THEME_LIQUID ? ' is-active' : ''}`}
        onClick={() => setTheme(UI_THEME_LIQUID)}
        aria-pressed={theme === UI_THEME_LIQUID}
        title="Liquid Glass UI"
      >
        Liquid
      </button>
      <button
        type="button"
        className={`ui-theme-switcher__option${theme === UI_THEME_CLASSIC ? ' is-active' : ''}`}
        onClick={() => setTheme(UI_THEME_CLASSIC)}
        aria-pressed={theme === UI_THEME_CLASSIC}
        title="Classic UI"
      >
        Classic
      </button>
    </div>
  );
}

export default UiThemeSwitcher;
