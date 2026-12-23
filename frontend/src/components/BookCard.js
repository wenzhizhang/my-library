import React from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../AuthContext';
import { MEDIA_BASE_URL } from './Config';
import { LIBRARY_PATH } from '../config';

const BookCard = ({ book, onDelete, protectLevel = 0, showCheckbox = false, checked = false, onCheckChange }) => {
  const navigate = useNavigate();
  const { t } = useTranslation();
  const { isAuthenticated } = useAuth();
  const [showConfirm, setShowConfirm] = React.useState(false);

  const handleViewDetails = () => {
    navigate(`${LIBRARY_PATH}/books/${book.id}`, {
      state: { from: window.location.pathname + window.location.search },
    });
  };

  const handleEdit = () => {
    navigate(`${LIBRARY_PATH}/books/edit/${book.id}`, {
      state: { from: window.location.pathname + window.location.search },
    });
  };

  const handleDelete = async () => {
    try {
      const axios = (await import('axios')).default;
      await axios.delete(`${window.location.origin}/api/books/${book.id}`);
      setShowConfirm(false);
      if (onDelete) onDelete(book.id);
    } catch (err) {
      console.error('Error deleting book:', err);
    }
  };

  return (
    <>
    <div className="card">
      {book.thumb_image && (
        <img
          src={`${MEDIA_BASE_URL}/${book.thumb_image}`}
          alt={book.title_cn || book.title}
          className="card-image hvr-float-shadow"
        />
      )}
      <h3 className="card-title">{book.title_cn || book.title}</h3>
      <p className="caption">{t('bookForm.isbn')}: {book.isbn}</p>
      <p className="caption">{t('bookForm.authors')}: {book.authors ? book.authors.join(', ') : t('common.unknown')}</p>
      <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6, justifyContent: 'center' }}>
        <button className="btn-pill-link" onClick={handleViewDetails}>{t('common.view')}</button>
        {isAuthenticated && protectLevel < 2 && (
          <button className="btn-pill-link" onClick={handleEdit}>{t('common.edit')}</button>
        )}
        {isAuthenticated && protectLevel < 1 && (
          <button className="btn-pill-link" onClick={() => setShowConfirm(true)} style={{ color: '#ff3b30' }}>{t('common.delete')}</button>
        )}
        {showCheckbox && (
          <label style={{ display: 'flex', alignItems: 'center', gap: 4, marginLeft: 'auto', cursor: 'pointer', fontSize: 13, color: '#86868b' }}>
            <input
              type="checkbox"
              checked={checked}
              onChange={(e) => onCheckChange && onCheckChange(book.id, e.target.checked)}
            />
            {t('common.select')}
          </label>
        )}
      </div>
    </div>

    {showConfirm && (
      <div className="glass-modal-overlay" style={{ zIndex: 10001 }} onClick={() => setShowConfirm(false)}>
        <div className="glass-modal glass-modal-sm" onClick={(e) => e.stopPropagation()}>
          <h3 style={{ margin: '0 0 8px', fontSize: 18 }}>
            {t('common.deleteConfirm')}
          </h3>
          <p className="glass-modal-text">
            {t('common.cannotUndo')}
          </p>
          <div style={{ display: 'flex', gap: 12, justifyContent: 'center' }}>
            <button className="btn-pill-link" onClick={() => setShowConfirm(false)}>{t('common.cancel')}</button>
            <button className="btn-pill-link" onClick={handleDelete} style={{ color: '#ff3b30' }}>{t('common.delete')}</button>
          </div>
        </div>
      </div>
    )}
    </>
  );
};

export default BookCard;
