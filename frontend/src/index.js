import React from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter as Router, Routes, Route } from 'react-router-dom';
import App from './App';
import MyLibrary from './MyLibrary';
import { UiThemeProvider, applyUiTheme, getStoredUiTheme } from './UiThemeContext';
import './liquid-glass.css';
import './classic-theme.css';

applyUiTheme(getStoredUiTheme());

const root = createRoot(document.getElementById('root'));
root.render(
  <React.StrictMode>
    <UiThemeProvider>
      <Router>
        <Routes>
          <Route path="/" element={<App />} />
          <Route path="/my-library/*" element={<MyLibrary />} />
          <Route path="*" element={<App />} />
        </Routes>
      </Router>
    </UiThemeProvider>
  </React.StrictMode>
);
