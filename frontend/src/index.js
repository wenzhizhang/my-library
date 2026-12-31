import React from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter as Router, Routes, Route } from 'react-router-dom';
import App from './App';
import MyLibrary from './MyLibrary';
import {
  UiThemeProvider,
  applyUiTheme,
  getStoredUiTheme,
  resolveUiThemeForPath,
} from './UiThemeContext';
import './liquid-glass.css';
import './classic-theme.css';

applyUiTheme(resolveUiThemeForPath(getStoredUiTheme(), window.location.pathname));

const root = createRoot(document.getElementById('root'));
root.render(
  <React.StrictMode>
    <Router>
      <UiThemeProvider>
        <Routes>
          <Route path="/my-library/*" element={<MyLibrary />} />
          <Route path="/*" element={<App />} />
        </Routes>
      </UiThemeProvider>
    </Router>
  </React.StrictMode>
);
