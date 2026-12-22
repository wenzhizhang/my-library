import React, { useState } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import axios from 'axios';
import { API_BASE_URL } from './Config';

const ProjectFormPage = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const editProject = location.state?.project;

  const [formData, setFormData] = useState({
    name: editProject?.name || '',
    description: editProject?.description || '',
    url: editProject?.url || '',
    icon_url: editProject?.icon_url || '',
    sort_order: editProject?.sort_order || 0,
  });
  const [editId] = useState(editProject?.id || null);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState(null);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setFormData((prev) => ({
      ...prev,
      [name]: name === 'sort_order' ? parseInt(value) || 0 : value,
    }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!formData.name.trim()) {
      setError('Application name is required');
      return;
    }

    setSubmitting(true);
    setError(null);

    try {
      if (editId) {
        await axios.put(`${window.location.origin}${API_BASE_URL}/applications/${editId}`, formData);
      } else {
        await axios.post(`${window.location.origin}${API_BASE_URL}/applications/`, formData);
      }
      navigate('/projects');
    } catch (err) {
      console.error('Error saving application:', err);
      setError('Failed to save application. Please try again.');
    }
    setSubmitting(false);
  };

  return (
    <div className="project-form-page">
      <div className="project-form-header">
        <h1>{editId ? 'Edit Application' : 'Register New Application'}</h1>
        <p className="project-form-subtitle">
          {editId ? 'Update your application details' : 'Add a new project to your portfolio'}
        </p>
      </div>

      <div className="project-form-card">
        {error && <div className="project-error">{error}</div>}

        <form onSubmit={handleSubmit}>
          <div className="project-field">
            <label htmlFor="name" className="project-label">
              Application Name <span>*</span>
            </label>
            <input
              type="text"
              id="name"
              name="name"
              className="project-input"
              value={formData.name}
              onChange={handleChange}
              placeholder="e.g. My Library"
            />
          </div>

          <div className="project-field">
            <label htmlFor="description" className="project-label">
              Description
            </label>
            <textarea
              id="description"
              name="description"
              className="project-input"
              value={formData.description}
              onChange={handleChange}
              placeholder="A brief description of your application..."
              rows={3}
            />
          </div>

          <div className="project-field">
            <label htmlFor="url" className="project-label">
              URL
            </label>
            <input
              type="text"
              id="url"
              name="url"
              className="project-input"
              value={formData.url}
              onChange={handleChange}
              placeholder="e.g. /my-library or https://example.com"
            />
          </div>

          <div className="project-field">
            <label htmlFor="icon_url" className="project-label">
              Icon URL
            </label>
            <input
              type="text"
              id="icon_url"
              name="icon_url"
              className="project-input"
              value={formData.icon_url}
              onChange={handleChange}
              placeholder="URL to application icon (optional)"
            />
          </div>

          <div className="project-field">
            <label htmlFor="sort_order" className="project-label">
              Sort Order
            </label>
            <input
              type="number"
              id="sort_order"
              name="sort_order"
              className="project-input"
              value={formData.sort_order}
              onChange={handleChange}
              placeholder="0"
              min="0"
              style={{ width: 110 }}
            />
          </div>

          <div className="project-actions">
            <button
              type="button"
              className="btn-ghost-pill"
              onClick={() => navigate('/projects')}
            >
              Cancel
            </button>
            <button
              type="submit"
              className="pill-button primary"
              disabled={submitting}
              style={submitting ? { opacity: 0.6, cursor: 'not-allowed' } : undefined}
            >
              {submitting ? 'Registering...' : 'Register Application'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};

export default ProjectFormPage;
