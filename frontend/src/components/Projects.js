import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import axios from 'axios';
import { API_BASE_URL } from './Config';

const Projects = () => {
  const [projects, setProjects] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const navigate = useNavigate();

  useEffect(() => {
    fetchProjects();
  }, []);

  const fetchProjects = async () => {
    setLoading(true);
    setError(null);
    try {
      const response = await axios.get(
        `${window.location.origin}${API_BASE_URL}/applications/?limit=50&sort_by=sort_order`
      );
      setProjects(response.data.applications || []);
    } catch (err) {
      console.error('Error fetching projects:', err);
      setError('Failed to load projects');
    }
    setLoading(false);
  };

  if (loading) {
    return (
      <div className="projects-page">
        <div className="projects-loading">
          <p>Loading...</p>
        </div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="projects-page">
        <div className="projects-error">
          <p>{error}</p>
          <button className="btn-ghost-pill" onClick={fetchProjects}>
            Retry
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="projects-page">
      <div className="projects-header">
        <h1>My Projects</h1>
        <p className="projects-subtitle">Applications and experiments I've built</p>
      </div>

      <div className="projects-grid">
        {projects.length === 0 && (
          <div className="projects-empty">
            <p>No applications registered yet.</p>
          </div>
        )}

        {projects.map((project) => (
          <div
            key={project.id}
            className={`project-card${project.url ? ' is-clickable' : ''}`}
            onClick={() => project.url && window.location.assign(project.url)}
          >
            {project.icon_url && (
              <div className="project-card-icon">
                <img src={project.icon_url} alt={project.name} />
              </div>
            )}

            <h3>{project.name}</h3>

            {project.description && (
              <p>
                {project.description.length > 120
                  ? project.description.substring(0, 120) + '...'
                  : project.description}
              </p>
            )}
          </div>
        ))}
      </div>

      <div className="projects-back">
        <button className="btn-ghost-pill" onClick={() => navigate('/')}>
          ← Back to Home
        </button>
      </div>
    </div>
  );
};

export default Projects;
