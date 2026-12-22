import React, { useState, useEffect, useRef } from 'react';
import { createPortal } from 'react-dom';

function SearchableSelect({
  label,
  value,
  onChange,
  options,
  placeholder = 'Search and select...',
  required = false,
  dark = false,
  error,
  addNewLink,
  addNewLabel = '+ New',
  onAddNew,
  keepSearchOnSelect = false,
  renderOption = null,
}) {
  const [search, setSearch] = useState('');
  const [isOpen, setIsOpen] = useState(false);
  const wrapperRef = useRef(null);
  const dropdownRef = useRef(null);
  const timerRef = useRef(null);

  useEffect(() => {
    if (!isOpen) return;
    const close = (e) => {
      if (dropdownRef.current && dropdownRef.current.contains(e.target)) return;
      setIsOpen(false);
    };
    window.addEventListener('scroll', close, true);
    return () => window.removeEventListener('scroll', close, true);
  }, [isOpen]);

  useEffect(() => {
    return () => {
      clearTimeout(timerRef.current);
    };
  }, []);

  const filteredOptions = options.filter(opt =>
    (opt.name || '').toLowerCase().includes(search.toLowerCase())
  );

  const selectedOption = options.find(opt => opt.id === value);

  const dropdownPos = (() => {
    if (!isOpen || !wrapperRef.current) return null;
    const rect = wrapperRef.current.getBoundingClientRect();
    return {
      top: rect.bottom + window.scrollY,
      left: rect.left + window.scrollX,
      width: rect.width,
    };
  })();

  const dropdownPortal = isOpen && filteredOptions.length > 0 && dropdownPos && createPortal(
    <div
      ref={dropdownRef}
      className={`searchable-select__dropdown${dark ? ' searchable-select__dropdown--dark' : ''}`}
      style={{
        position: 'absolute',
        top: dropdownPos.top,
        left: dropdownPos.left,
        width: dropdownPos.width,
      }}
      onMouseDown={(e) => e.preventDefault()}
    >
      {filteredOptions.map(opt => (
        <div
          key={opt.id}
          className={`searchable-select__option${opt.id === value ? ' searchable-select__option--selected' : ''}${dark ? ' searchable-select__option--dark' : ''}`}
          onClick={() => {
            onChange(opt.id);
            if (!keepSearchOnSelect) {
              setSearch('');
              setIsOpen(false);
            }
          }}
        >
          {renderOption ? renderOption(opt) : opt.name}
        </div>
      ))}
    </div>,
    document.body
  );

  return (
    <div ref={wrapperRef} className="searchable-select">
      <label className={`searchable-select__label${dark ? ' searchable-select__label--dark' : ''}`}>
        <span>
          {label}
          {required && <span className="searchable-select__required">*</span>}
        </span>
        {(addNewLink || onAddNew) && (
          addNewLink ? (
            <a
              href={addNewLink}
              target="_blank"
              rel="noopener noreferrer"
              onClick={(e) => e.stopPropagation()}
              className={`searchable-select__add${dark ? ' searchable-select__add--dark' : ''}`}
            >
              {addNewLabel}
            </a>
          ) : (
            <button
              type="button"
              onClick={(e) => { e.preventDefault(); e.stopPropagation(); onAddNew(); }}
              className={`searchable-select__add${dark ? ' searchable-select__add--dark' : ''}`}
            >
              {addNewLabel}
            </button>
          )
        )}
      </label>
      <input
        type="text"
        value={isOpen ? search : (selectedOption ? selectedOption.name : '')}
        onChange={(e) => {
          setSearch(e.target.value);
          setIsOpen(true);
        }}
        onFocus={() => {
          if (!keepSearchOnSelect) setSearch('');
          setIsOpen(true);
        }}
        onBlur={() => {
          timerRef.current = setTimeout(() => setIsOpen(false), 150);
        }}
        placeholder={placeholder}
        className={`searchable-select__input${dark ? ' searchable-select__input--dark' : ''}`}
      />
      {error && (
        <div className="searchable-select__error">
          {error}
        </div>
      )}
      {dropdownPortal}
    </div>
  );
}

export default SearchableSelect;
