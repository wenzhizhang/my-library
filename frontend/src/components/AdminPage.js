import React, { useCallback, useEffect, useState } from 'react';
import axios from 'axios';
import { useTranslation } from 'react-i18next';
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { API_BASE_URL } from './Config';
import { useAuth } from '../AuthContext';
import './AdminPage.css';

const formatBytes = (value) => {
  const bytes = Number(value) || 0;
  if (bytes < 1024) return `${bytes} B`;
  const units = ['KB', 'MB', 'GB', 'TB'];
  let n = bytes / 1024;
  let i = 0;
  while (n >= 1024 && i < units.length - 1) {
    n /= 1024;
    i += 1;
  }
  return `${n.toFixed(n >= 10 ? 0 : 1)} ${units[i]}`;
};

const formatDuration = (seconds) => {
  const total = Number(seconds) || 0;
  const days = Math.floor(total / 86400);
  const hours = Math.floor((total % 86400) / 3600);
  const minutes = Math.floor((total % 3600) / 60);
  if (days > 0) return `${days}d ${hours}h`;
  if (hours > 0) return `${hours}h ${minutes}m`;
  return `${minutes}m`;
};

const StatCard = ({ label, value, sub }) => (
  <div className="admin-stat-card">
    <div className="admin-stat-label">{label}</div>
    <div className="admin-stat-value">{value}</div>
    {sub && <div className="admin-stat-sub">{sub}</div>}
  </div>
);

function ListEditor({ items, onChange, placeholder }) {
  const { t } = useTranslation();
  const update = (index, value) => {
    const next = [...items];
    next[index] = value;
    onChange(next);
  };
  const remove = (index) => onChange(items.filter((_, i) => i !== index));
  const add = () => onChange([...items, '']);

  return (
    <div className="admin-list-editor">
      {items.map((item, index) => (
        <div className="admin-list-row" key={index}>
          <input
            className="admin-input"
            value={item}
            placeholder={placeholder}
            onChange={(e) => update(index, e.target.value)}
          />
          <button
            type="button"
            className="admin-icon-btn"
            onClick={() => remove(index)}
            aria-label={t('common.delete')}
          >
            ×
          </button>
        </div>
      ))}
      <button type="button" className="admin-btn admin-btn-ghost" onClick={add}>
        + {t('admin.addItem')}
      </button>
    </div>
  );
}

function StringsEditor({ data, onChange }) {
  const { t } = useTranslation();
  return (
    <ListEditor
      items={data}
      onChange={onChange}
      placeholder={t('admin.itemPlaceholder')}
    />
  );
}

function BookOptionsEditor({ data, onChange }) {
  const { t } = useTranslation();
  const fields = [
    { key: 'binding_types', label: t('admin.config.bindingTypes') },
    { key: 'paper_types', label: t('admin.config.paperTypes') },
    { key: 'languages', label: t('admin.config.languages') },
    { key: 'compose_types', label: t('admin.config.composeTypes') },
  ];
  return (
    <div className="admin-option-groups">
      {fields.map(({ key, label }) => (
        <div className="admin-option-group" key={key}>
          <h4>{label}</h4>
          <ListEditor
            items={data[key] || []}
            onChange={(items) => onChange({ ...data, [key]: items })}
            placeholder={label}
          />
        </div>
      ))}
    </div>
  );
}

function BackgroundsEditor({ data, onChange }) {
  const { t } = useTranslation();
  const backgrounds = data.backgrounds || [];
  const updateItem = (index, field, value) => {
    const next = backgrounds.map((item, i) =>
      i === index ? { ...item, [field]: value } : item
    );
    onChange({ ...data, backgrounds: next });
  };
  const removeItem = (index) => {
    const next = backgrounds.filter((_, i) => i !== index);
    onChange({ ...data, backgrounds: next });
  };
  const addItem = () => {
    const id = `bg${Date.now()}`;
    onChange({
      ...data,
      backgrounds: [...backgrounds, { id, name: id, url: 'https://' }],
    });
  };
  return (
    <div className="admin-rows-editor">
      <label className="admin-field">
        <span>{t('admin.config.defaultBackground')}</span>
        <select
          className="admin-input"
          value={data.default || ''}
          onChange={(e) => onChange({ ...data, default: e.target.value })}
        >
          {backgrounds.map((bg) => (
            <option key={bg.id} value={bg.id}>
              {bg.name || bg.id}
            </option>
          ))}
        </select>
      </label>
      <div className="admin-rows-header">
        <span>{t('admin.config.backgroundId')}</span>
        <span>{t('common.name')}</span>
        <span>{t('admin.config.url')}</span>
        <span />
      </div>
      {backgrounds.map((bg, index) => (
        <div className="admin-row-grid" key={index}>
          <input
            className="admin-input"
            value={bg.id}
            onChange={(e) => updateItem(index, 'id', e.target.value)}
            placeholder="bg1"
          />
          <input
            className="admin-input"
            value={bg.name}
            onChange={(e) => updateItem(index, 'name', e.target.value)}
            placeholder={t('common.name')}
          />
          <input
            className="admin-input"
            value={bg.url}
            onChange={(e) => updateItem(index, 'url', e.target.value)}
            placeholder="https://..."
          />
          <button
            type="button"
            className="admin-icon-btn"
            onClick={() => removeItem(index)}
            aria-label={t('common.delete')}
          >
            ×
          </button>
        </div>
      ))}
      <button type="button" className="admin-btn admin-btn-ghost" onClick={addItem}>
        + {t('admin.addItem')}
      </button>
    </div>
  );
}

function ProjectsEditor({ data, onChange }) {
  const { t } = useTranslation();
  const projects = Array.isArray(data) ? data : [];
  const updateItem = (index, field, value) => {
    onChange(
      projects.map((item, i) => (i === index ? { ...item, [field]: value } : item))
    );
  };
  const removeItem = (index) => onChange(projects.filter((_, i) => i !== index));
  const addItem = () =>
    onChange([
      ...projects,
      { name: '', description: '', url: '', icon_url: '', sort_order: projects.length + 1 },
    ]);
  return (
    <div className="admin-rows-editor">
      {projects.map((project, index) => (
        <div className="admin-project-card" key={index}>
          <div className="admin-row-grid admin-row-grid--project">
            <input
              className="admin-input"
              value={project.name}
              onChange={(e) => updateItem(index, 'name', e.target.value)}
              placeholder={t('common.name')}
            />
            <input
              className="admin-input"
              value={project.url || ''}
              onChange={(e) => updateItem(index, 'url', e.target.value)}
              placeholder="URL"
            />
            <input
              className="admin-input"
              value={project.icon_url || ''}
              onChange={(e) => updateItem(index, 'icon_url', e.target.value)}
              placeholder="Icon URL"
            />
            <input
              className="admin-input"
              type="number"
              value={project.sort_order ?? 0}
              onChange={(e) =>
                updateItem(index, 'sort_order', Number(e.target.value) || 0)
              }
              aria-label={t('admin.config.sortOrder')}
            />
            <button
              type="button"
              className="admin-icon-btn"
              onClick={() => removeItem(index)}
              aria-label={t('common.delete')}
            >
              ×
            </button>
          </div>
          <textarea
            className="admin-input admin-textarea"
            value={project.description || ''}
            onChange={(e) => updateItem(index, 'description', e.target.value)}
            placeholder={t('admin.config.description')}
            rows={2}
          />
        </div>
      ))}
      <button type="button" className="admin-btn admin-btn-ghost" onClick={addItem}>
        + {t('admin.addItem')}
      </button>
    </div>
  );
}

function ConfigEditor({ config, onSaved }) {
  const { t } = useTranslation();
  const [draft, setDraft] = useState(config.data);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  useEffect(() => {
    setDraft(config.data);
    setMessage('');
    setError('');
  }, [config.data, config.key]);

  const save = async () => {
    setSaving(true);
    setMessage('');
    setError('');
    try {
      const res = await axios.put(
        `${window.location.origin}${API_BASE_URL}/admin/config/${config.key}`,
        draft
      );
      onSaved(res.data);
      setMessage(t('admin.saved'));
    } catch (err) {
      setError(err?.response?.data?.detail || t('settings.saveFailed'));
    } finally {
      setSaving(false);
    }
  };

  const reset = async () => {
    setSaving(true);
    setMessage('');
    setError('');
    try {
      const res = await axios.post(
        `${window.location.origin}${API_BASE_URL}/admin/config/${config.key}/reset`
      );
      setDraft(res.data.data);
      onSaved(res.data);
      setMessage(t('admin.resetDone'));
    } catch (err) {
      setError(err?.response?.data?.detail || t('settings.saveFailed'));
    } finally {
      setSaving(false);
    }
  };

  const simpleKey = {
    purchase_stores: ['purchase_stores'],
    nations: ['nations'],
    dynasties: ['dynasties'],
  }[config.key];

  return (
    <div className="admin-config-editor">
      <div className="admin-config-head">
        <div>
          <h3>{t(`admin.config.${config.key}`)}</h3>
          <p>{t(`admin.config.${config.key}Hint`)}</p>
        </div>
        <span className={`admin-badge ${config.overridden ? 'admin-badge-custom' : ''}`}>
          {config.overridden ? t('admin.customized') : t('admin.default')}
        </span>
      </div>

      {simpleKey && (
        <StringsEditor
          data={draft[simpleKey[0]] || []}
          onChange={(items) => setDraft({ ...draft, [simpleKey[0]]: items })}
        />
      )}
      {config.key === 'book_field_options' && (
        <BookOptionsEditor data={draft} onChange={setDraft} />
      )}
      {config.key === 'backgrounds' && (
        <BackgroundsEditor data={draft} onChange={setDraft} />
      )}
      {config.key === 'projects' && (
        <ProjectsEditor data={draft} onChange={setDraft} />
      )}

      {error && <p className="admin-message admin-message-error">{error}</p>}
      {message && <p className="admin-message admin-message-success">{message}</p>}

      <div className="admin-config-actions">
        <button
          type="button"
          className="admin-btn admin-btn-primary"
          onClick={save}
          disabled={saving}
        >
          {saving ? t('common.saving') : t('common.save')}
        </button>
        <button
          type="button"
          className="admin-btn admin-btn-ghost"
          onClick={reset}
          disabled={saving || !config.overridden}
        >
          {t('admin.reset')}
        </button>
      </div>
    </div>
  );
}

function OverviewPanel() {
  const { t } = useTranslation();
  const [overview, setOverview] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [monitorTab, setMonitorTab] = useState('traffic');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await axios.get(`${window.location.origin}${API_BASE_URL}/admin/overview`);
      setOverview(res.data);
    } catch (err) {
      setError(t('admin.loadFailed'));
    } finally {
      setLoading(false);
    }
  }, [t]);

  useEffect(() => {
    load();
  }, [load]);

  if (loading) return <p className="admin-loading">{t('common.loading')}</p>;
  if (error || !overview) return <p className="admin-message admin-message-error">{error}</p>;

  const { traffic, library, storage, system } = overview;
  const daily = traffic.daily || [];
  const monitorTabs = [
    { key: 'traffic', label: t('admin.overview.traffic') },
    { key: 'recent', label: t('admin.overview.recentVisits') },
    { key: 'library', label: t('admin.overview.library') },
  ];
  const activeMonitorLabel =
    monitorTabs.find((item) => item.key === monitorTab)?.label || '';

  return (
    <div className="admin-overview">
      <div className="admin-config-layout admin-overview-layout">
        <nav
          className="admin-config-nav"
          role="tablist"
          aria-label={t('admin.tabs.overview')}
        >
          {monitorTabs.map((item) => (
            <button
              key={item.key}
              type="button"
              role="tab"
              aria-selected={monitorTab === item.key}
              className={`admin-config-tab ${monitorTab === item.key ? 'active' : ''}`}
              onClick={() => setMonitorTab(item.key)}
            >
              <span>{item.label}</span>
            </button>
          ))}
        </nav>

        <div className="admin-overview-main">
          <div className="admin-overview-head">
            <h3 className="admin-section-title">{activeMonitorLabel}</h3>
            <button type="button" className="admin-btn admin-btn-ghost" onClick={load}>
              {t('admin.refresh')}
            </button>
          </div>

          {monitorTab === 'traffic' && (
            <div className="admin-tab-panel">
              <div className="admin-stat-grid">
                <StatCard label={t('admin.overview.totalVisits')} value={traffic.total_visits} />
                <StatCard label={t('admin.overview.todayVisits')} value={traffic.today_visits} />
                <StatCard
                  label={t('admin.overview.last7Days')}
                  value={traffic.last_7_days_visits}
                />
                <StatCard
                  label={t('admin.overview.uniqueVisitors')}
                  value={traffic.unique_visitors}
                  sub={`${t('admin.overview.today')}: ${traffic.unique_visitors_today}`}
                />
              </div>

              <div className="admin-panel-grid">
                <div className="admin-panel">
                  <h4>{t('admin.overview.visitsTrend')}</h4>
                  <ResponsiveContainer width="100%" height={240}>
                    <BarChart data={daily}>
                      <CartesianGrid strokeDasharray="3 3" stroke="rgba(11,18,32,0.08)" />
                      <XAxis dataKey="date" tick={{ fontSize: 11 }} tickFormatter={(v) => v.slice(5)} />
                      <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
                      <Tooltip />
                      <Bar dataKey="count" fill="#0a84ff" radius={[4, 4, 0, 0]} />
                    </BarChart>
                  </ResponsiveContainer>
                </div>
                <div className="admin-panel">
                  <h4>{t('admin.overview.topPaths')}</h4>
                  <div className="admin-table-wrap">
                    <table className="admin-table">
                      <thead>
                        <tr>
                          <th>{t('admin.path')}</th>
                          <th>{t('admin.count')}</th>
                        </tr>
                      </thead>
                      <tbody>
                        {traffic.top_paths.map((item) => (
                          <tr key={item.path}>
                            <td className="admin-cell-path">{item.path}</td>
                            <td>{item.count}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </div>
              </div>
            </div>
          )}

          {monitorTab === 'recent' && (
            <div className="admin-tab-panel admin-overview-recent">
              <div className="admin-panel">
                <div className="admin-table-wrap">
                  <table className="admin-table">
                    <thead>
                      <tr>
                        <th>{t('admin.time')}</th>
                        <th>IP</th>
                        <th>{t('admin.path')}</th>
                      </tr>
                    </thead>
                    <tbody>
                      {traffic.recent.map((visit, index) => (
                        <tr key={`${visit.timestamp}-${index}`}>
                          <td>{visit.timestamp ? visit.timestamp.replace('T', ' ').slice(0, 19) : '-'}</td>
                          <td>{visit.ip}</td>
                          <td className="admin-cell-path">{visit.path}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          )}

          {monitorTab === 'library' && (
            <div className="admin-tab-panel">
              <div className="admin-stat-grid">
                <StatCard label={t('admin.overview.users')} value={library.total_users} />
                <StatCard label={t('admin.overview.admins')} value={library.total_admins} />
                <StatCard label={t('admin.overview.userBooks')} value={library.total_user_books} />
                <StatCard label={t('admin.overview.demoBooks')} value={library.demo_books} />
              </div>

              <div className="admin-panel-grid">
                <div className="admin-panel">
                  <h4>{t('admin.overview.storage')}</h4>
                  <dl className="admin-kv">
                    <div><dt>{t('admin.overview.dataSize')}</dt><dd>{formatBytes(storage.data_dir_size)}</dd></div>
                    <div><dt>{t('admin.overview.diskFree')}</dt><dd>{formatBytes(storage.disk_free)}</dd></div>
                    <div><dt>{t('admin.overview.diskUsed')}</dt><dd>{formatBytes(storage.disk_used)}</dd></div>
                  </dl>
                  <div className="admin-table-wrap admin-db-list">
                    <table className="admin-table">
                      <thead>
                        <tr>
                          <th>{t('admin.overview.database')}</th>
                          <th>{t('admin.overview.size')}</th>
                        </tr>
                      </thead>
                      <tbody>
                        {(storage.databases || []).slice(0, 12).map((file) => (
                          <tr key={file.name}>
                            <td className="admin-cell-path">{file.name}</td>
                            <td>{formatBytes(file.size)}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </div>
                <div className="admin-panel">
                  <h4>{t('admin.overview.system')}</h4>
                  <dl className="admin-kv">
                    <div><dt>{t('admin.overview.uptime')}</dt><dd>{formatDuration(system.uptime_seconds)}</dd></div>
                    <div><dt>{t('admin.overview.memory')}</dt><dd>{formatBytes(system.memory_rss)}</dd></div>
                    <div>
                      <dt>{t('admin.overview.load')}</dt>
                      <dd>{(system.load_average || []).map((v) => Number(v).toFixed(2)).join(' / ')}</dd>
                    </div>
                    <div><dt>{t('admin.overview.python')}</dt><dd>{system.python_version}</dd></div>
                  </dl>
                </div>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

function ConfigPanel() {
  const { t } = useTranslation();
  const [configs, setConfigs] = useState([]);
  const [activeKey, setActiveKey] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await axios.get(`${window.location.origin}${API_BASE_URL}/admin/config`);
      const list = res.data.configs || [];
      setConfigs(list);
      setActiveKey((current) => current || (list[0]?.key ?? ''));
    } catch (err) {
      setError(t('admin.loadFailed'));
    } finally {
      setLoading(false);
    }
  }, [t]);

  useEffect(() => {
    load();
  }, [load]);

  const handleSaved = (updated) => {
    setConfigs((list) =>
      list.map((item) => (item.key === updated.key ? { ...item, ...updated } : item))
    );
  };

  if (loading) return <p className="admin-loading">{t('common.loading')}</p>;
  if (error) return <p className="admin-message admin-message-error">{error}</p>;

  const active = configs.find((item) => item.key === activeKey);
  return (
    <div className="admin-config-layout">
      <nav className="admin-config-nav" aria-label={t('admin.configTitle')}>
        {configs.map((config) => (
          <button
            key={config.key}
            type="button"
            className={`admin-config-tab ${config.key === activeKey ? 'active' : ''}`}
            onClick={() => setActiveKey(config.key)}
          >
            <span>{t(`admin.config.${config.key}`)}</span>
            {config.overridden && <i className="admin-dot" aria-hidden="true" />}
          </button>
        ))}
      </nav>
      {active && <ConfigEditor config={active} onSaved={handleSaved} />}
    </div>
  );
}

function UsersPanel() {
  const { t } = useTranslation();
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [savingId, setSavingId] = useState(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const res = await axios.get(`${window.location.origin}${API_BASE_URL}/admin/users`);
      setUsers(res.data.users || []);
    } catch (err) {
      setError(t('admin.loadFailed'));
    } finally {
      setLoading(false);
    }
  }, [t]);

  useEffect(() => {
    load();
  }, [load]);

  const changeRole = async (userId, role) => {
    setSavingId(userId);
    setError('');
    try {
      const res = await axios.put(
        `${window.location.origin}${API_BASE_URL}/admin/users/${userId}/role`,
        { role }
      );
      setUsers((list) =>
        list.map((u) => (u.id === userId ? { ...u, role: res.data.role } : u))
      );
    } catch (err) {
      setError(err?.response?.data?.detail || t('settings.saveFailed'));
    } finally {
      setSavingId(null);
    }
  };

  if (loading) return <p className="admin-loading">{t('common.loading')}</p>;

  return (
    <div className="admin-panel">
      {error && <p className="admin-message admin-message-error">{error}</p>}
      <div className="admin-table-wrap">
        <table className="admin-table">
          <thead>
            <tr>
              <th>ID</th>
              <th>{t('common.name')}</th>
              <th>{t('admin.role')}</th>
              <th>{t('admin.books')}</th>
              <th>{t('admin.overview.size')}</th>
            </tr>
          </thead>
          <tbody>
            {users.map((member) => (
              <tr key={member.id}>
                <td>{member.id}</td>
                <td>{member.username}</td>
                <td>
                  {member.role === 'owner' ? (
                    <span className="admin-badge admin-badge-owner">{t('admin.roles.owner')}</span>
                  ) : (
                    <select
                      className="admin-input admin-role-select"
                      value={member.role}
                      disabled={savingId === member.id}
                      onChange={(e) => changeRole(member.id, e.target.value)}
                    >
                      <option value="user">{t('admin.roles.user')}</option>
                      <option value="admin">{t('admin.roles.admin')}</option>
                    </select>
                  )}
                </td>
                <td>{member.book_count}</td>
                <td>{formatBytes(member.db_size)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

const AdminPage = () => {
  const { t } = useTranslation();
  const { isAuthenticated, user, isAdmin, isOwner } = useAuth();
  const [tab, setTab] = useState('overview');

  if (isAuthenticated && !user) {
    return (
      <div className="admin-page">
        <div className="container">
          <p className="admin-loading">{t('common.loading')}</p>
        </div>
      </div>
    );
  }

  if (!isAdmin) {
    return (
      <div className="admin-page">
        <div className="container">
          <h1 className="settings-title">{t('admin.title')}</h1>
          <p className="admin-message admin-message-error">{t('admin.forbidden')}</p>
        </div>
      </div>
    );
  }

  return (
    <div className="admin-page">
      <div className="container">
        <h1 className="settings-title">{t('admin.title')}</h1>
        <div className="admin-tabs" role="tablist">
          <button
            type="button"
            role="tab"
            aria-selected={tab === 'overview'}
            className={`admin-tab ${tab === 'overview' ? 'active' : ''}`}
            onClick={() => setTab('overview')}
          >
            {t('admin.tabs.overview')}
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={tab === 'config'}
            className={`admin-tab ${tab === 'config' ? 'active' : ''}`}
            onClick={() => setTab('config')}
          >
            {t('admin.tabs.config')}
          </button>
          {isOwner && (
            <button
              type="button"
              role="tab"
              aria-selected={tab === 'users'}
              className={`admin-tab ${tab === 'users' ? 'active' : ''}`}
              onClick={() => setTab('users')}
            >
              {t('admin.tabs.users')}
            </button>
          )}
        </div>

        <section className="admin-content">
          {tab === 'overview' && <OverviewPanel />}
          {tab === 'config' && <ConfigPanel />}
          {tab === 'users' && isOwner && <UsersPanel />}
        </section>
      </div>
    </div>
  );
};

export default AdminPage;
