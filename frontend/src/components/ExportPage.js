import React, { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../AuthContext';
import axios from 'axios';
import './Books.css';

const FORMATS = [
  { value: 'sql',      label: 'SQL',        ext: '.sql' },
  { value: 'csv',      label: 'CSV',         ext: '.csv' },
  { value: 'excel',    label: 'Excel',       ext: '.xlsx' },
  { value: 'markdown', label: 'Markdown',    ext: '.md' },
  { value: 'json',     label: 'JSON',        ext: '.json' },
];

const SCOPES = [
  'books', 'authors', 'publishers', 'brands', 'series',
  'categories', 'bookshelves', 'collections',
];

const ExportPage = () => {
  const { t } = useTranslation();
  const { isAuthenticated } = useAuth();
  const [format, setFormat] = useState('json');
  const [scope, setScope] = useState('books');
  const [exporting, setExporting] = useState(false);
  const [error, setError] = useState('');
  const [exportingDb, setExportingDb] = useState(false);

  const handleExportDatabase = async () => {
    setExportingDb(true);
    setError('');
    try {
      const response = await axios.get('/api/export/database', {
        responseType: 'blob',
      });

      const disposition = response.headers['content-disposition'];
      const match = disposition && /filename="?([^";]+)"?/i.exec(disposition);
      const pad = (n) => String(n).padStart(2, '0');
      const d = new Date();
      const stamp = `${d.getFullYear()}${pad(d.getMonth() + 1)}${pad(d.getDate())}-${pad(d.getHours())}${pad(d.getMinutes())}${pad(d.getSeconds())}`;
      const filename = match ? match[1] : `my-library-database-${stamp}.db`;

      const url = window.URL.createObjectURL(new Blob([response.data]));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', filename);
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
    } catch (err) {
      if (err.response?.status === 401) {
        setError(t('export.loginRequired'));
      } else if (err.response?.data instanceof Blob) {
        try {
          const text = await err.response.data.text();
          const parsed = JSON.parse(text);
          setError(parsed.detail || t('common.error'));
        } catch {
          setError(t('common.error'));
        }
      } else {
        setError(err.response?.data?.detail || t('common.error'));
      }
    } finally {
      setExportingDb(false);
    }
  };

  const handleExport = async () => {
    setExporting(true);
    setError('');
    try {
      const response = await axios.get('/api/export/', {
        params: { format, scope },
        responseType: 'blob',
      });

      const fmt = FORMATS.find((f) => f.value === format);
      const ext = fmt ? fmt.ext : `.${format}`;

      const url = window.URL.createObjectURL(new Blob([response.data]));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', `${scope}${ext}`);
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
    } catch (err) {
      if (err.response?.status === 401) {
        setError(t('export.loginRequired'));
      } else if (err.response?.data instanceof Blob) {
        try {
          const text = await err.response.data.text();
          const parsed = JSON.parse(text);
          setError(parsed.detail || t('common.error'));
        } catch {
          setError(t('common.error'));
        }
      } else {
        setError(err.response?.data?.detail || t('common.error'));
      }
    } finally {
      setExporting(false);
    }
  };


  return (
    <section className="section light export-page">
      <div style={{ maxWidth: 560, margin: '0 auto', padding: '20px 0' }}>
        <h1 className="section-heading" style={{ fontSize: 34 }}>{t('export.title')}</h1>

        {!isAuthenticated && (
          <div className="lg-notice lg-notice-warning" style={{ marginBottom: 20, textAlign: 'left' }}>
            {t('export.loginRequired')}
          </div>
        )}

        <div className="lg-card" style={{ textAlign: 'left', padding: 28 }}>
          <div style={{ marginBottom: 20 }}>
            <label className="glass-label">{t('export.format')}</label>
            <select
              className="glass-input"
              value={format}
              onChange={(e) => setFormat(e.target.value)}
              disabled={!isAuthenticated}
            >
              {FORMATS.map((f) => (
                <option key={f.value} value={f.value}>{f.label}</option>
              ))}
            </select>
          </div>

          <div style={{ marginBottom: 24 }}>
            <label className="glass-label">{t('export.scope')}</label>
            <select
              className="glass-input"
              value={scope}
              onChange={(e) => setScope(e.target.value)}
              disabled={!isAuthenticated}
            >
              {SCOPES.map((s) => (
                <option key={s} value={s}>{t(`export.scopes.${s}`)}</option>
              ))}
            </select>
          </div>

          {error && (
            <div className="lg-notice lg-notice-error" style={{ marginBottom: 16 }}>{error}</div>
          )}

          <button
            className="btn-primary-blue"
            onClick={handleExport}
            disabled={!isAuthenticated || exporting || exportingDb}
            style={{ width: '100%', padding: '13px 20px', marginBottom: 0 }}
          >
            {exporting ? t('export.exporting') : t('export.download')}
          </button>

          <div className="export-db-box" style={{
            marginTop: 18, padding: '16px 18px', borderRadius: 18,
            background: 'rgba(255, 255, 255, 0.42)',
            border: '1px solid rgba(255, 255, 255, 0.68)',
            boxShadow: 'inset 0 1px 0 rgba(255, 255, 255, 0.85)',
          }}>
            <p style={{ margin: 0, fontSize: 13, color: 'var(--lg-ink-2)', lineHeight: 1.55 }}>
              {t('export.databaseHint')}
            </p>
            <button
              className="btn-pill-link"
              onClick={handleExportDatabase}
              disabled={!isAuthenticated || exporting || exportingDb}
              style={{ width: '100%', marginTop: 12, padding: '12px 16px' }}
            >
              {exportingDb ? t('export.exporting') : t('export.downloadDatabase')}
            </button>
          </div>
        </div>
      </div>
    </section>
  );
};

export default ExportPage;
