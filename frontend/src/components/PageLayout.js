import React, { useState, useCallback, useMemo, useEffect, useRef } from 'react';
import { useTranslation } from 'react-i18next';
import { useLocation } from 'react-router-dom';
import './PageLayout.css';

const STORAGE_PREFIX = 'page_layout_';
const STATE_PREFIX = 'page_layout_state_';
const DEFAULTS = { columns: 'auto', viewMode: 'grid' };
const COLUMN_OPTIONS = [
  { value: 'auto', label: 'Auto' },
  { value: '2', label: '2 cols' },
  { value: '3', label: '3 cols' },
  { value: '4', label: '4 cols' },
  { value: '5', label: '5 cols' },
];

function loadPrefs(key) {
  try {
    const raw = localStorage.getItem(STORAGE_PREFIX + key);
    if (raw) return { ...DEFAULTS, ...JSON.parse(raw) };
  } catch { /* ignore */ }
  return { ...DEFAULTS };
}

function savePrefs(key, prefs) {
  try {
    localStorage.setItem(STORAGE_PREFIX + key, JSON.stringify(prefs));
  } catch { /* ignore */ }
}

function loadViewState(key) {
  try {
    const raw = sessionStorage.getItem(STATE_PREFIX + key);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

function saveViewState(key, state) {
  try {
    sessionStorage.setItem(STATE_PREFIX + key, JSON.stringify(state));
  } catch { /* ignore */ }
}

function flattenGridPages(pages) {
  const seen = new Set();
  const merged = [];
  for (const p of [...pages.keys()].sort((a, b) => a - b)) {
    for (const item of pages.get(p) || []) {
      if (item && item.id != null) {
        if (seen.has(item.id)) continue;
        seen.add(item.id);
      }
      merged.push(item);
    }
  }
  return merged;
}

export default function PageLayout({
  embedded = false,
  title,
  createButton,
  searchValue,
  onSearchChange,
  onSearch,
  searchPlaceholder,
  sortBy,
  sortOptions = [],
  onSort,
  limit,
  limitOptions = [10, 20, 50, 100],
  onLimitChange,
  page,
  totalPages,
  totalItems,
  onPageChange,
  layoutKey = 'default',
  extraToolbar,
  extraSearchSlot,
  items = [],
  renderItem,
  listColumns,
  sphereView,
}) {
  const { t } = useTranslation();
  const location = useLocation();
  const queryKey = useMemo(() => {
    const params = new URLSearchParams(location.search);
    params.delete('page');
    const qs = params.toString();
    return `${location.pathname}${qs ? `?${qs}` : ''}`;
  }, [location.pathname, location.search]);
  const stateKey = useMemo(() => `${layoutKey}__${queryKey}`, [layoutKey, queryKey]);

  const initialSavedRef = useRef(undefined);
  if (initialSavedRef.current === undefined) {
    const saved = loadViewState(stateKey);
    initialSavedRef.current = saved && Number(saved.page) === page ? saved : null;
  }

  const [prefs, setPrefs] = useState(() => loadPrefs(layoutKey));
  const [goToPage, setGoToPage] = useState('');
  const [loadingMore, setLoadingMore] = useState(false);
  const [gridItems, setGridItems] = useState(() => {
    const saved = initialSavedRef.current;
    if (saved && Array.isArray(saved.pages) && saved.pages.length) {
      return flattenGridPages(new Map(saved.pages));
    }
    return items;
  });
  const gridPagesRef = useRef(new Map(
    Array.isArray(initialSavedRef.current?.pages) ? initialSavedRef.current.pages : []
  ));
  const loadingMoreRef = useRef(false);
  const awaitingResetRef = useRef(false);
  const manualPageRef = useRef(false);
  const sentinelRef = useRef(null);
  const bodyRef = useRef(null);
  const listWrapRef = useRef(null);
  const scrollRef = useRef({
    body: Number(initialSavedRef.current?.scroll?.body) || 0,
    list: Number(initialSavedRef.current?.scroll?.list) || 0,
    window: Number(initialSavedRef.current?.scroll?.window) || 0,
  });
  const pendingRestoreRef = useRef(initialSavedRef.current ? { ...scrollRef.current } : null);
  const latestPageRef = useRef({ page, items });
  latestPageRef.current = { page, items };

  // Reset goToPage when page changes externally
  useEffect(() => { setGoToPage(''); }, [page]);

  const updatePrefs = useCallback((patch) => {
    setPrefs((prev) => {
      const next = { ...prev, ...patch };
      savePrefs(layoutKey, next);
      return next;
    });
  }, [layoutKey]);


  const viewMode = prefs.viewMode || 'grid';
  const columns = prefs.columns || 'auto';

  const VIEW_MODES = sphereView ? ['grid', 'list', 'sphere'] : ['grid', 'list'];
  const effectiveViewMode = viewMode === 'sphere' && !sphereView ? 'grid' : viewMode;
  const isGridMode = effectiveViewMode === 'grid';
  const isSphereFullPage = !embedded && effectiveViewMode === 'sphere' && !!sphereView;
  const nextViewMode = VIEW_MODES[(VIEW_MODES.indexOf(effectiveViewMode) + 1) % VIEW_MODES.length];

  const prevQueryKeyRef = useRef(queryKey);
  useEffect(() => {
    if (prevQueryKeyRef.current === queryKey) return;
    prevQueryKeyRef.current = queryKey;
    awaitingResetRef.current = true;
    loadingMoreRef.current = false;
    manualPageRef.current = false;
    gridPagesRef.current = new Map();
    pendingRestoreRef.current = null;
    scrollRef.current = { body: 0, list: 0, window: 0 };
    setLoadingMore(false);
    if (bodyRef.current) {
      bodyRef.current.scrollTop = 0;
    }
    if (listWrapRef.current) {
      listWrapRef.current.scrollTop = 0;
    }
    if (embedded) {
      window.scrollTo(0, 0);
    }
  }, [queryKey, embedded]);

  const prevGridModeRef = useRef(isGridMode);
  useEffect(() => {
    if (prevGridModeRef.current === isGridMode) return;
    prevGridModeRef.current = isGridMode;
    if (isGridMode) {
      const { page: currentPage, items: currentItems } = latestPageRef.current;
      gridPagesRef.current = new Map([[currentPage, currentItems]]);
      setGridItems(currentItems);
    } else {
      gridPagesRef.current = new Map();
      loadingMoreRef.current = false;
      setLoadingMore(false);
    }
    awaitingResetRef.current = false;
    manualPageRef.current = false;
  }, [isGridMode]);

  useEffect(() => {
    const pending = pendingRestoreRef.current;
    if (!pending) return;
    pendingRestoreRef.current = null;
    if (embedded) {
      window.scrollTo(0, pending.window || 0);
      scrollRef.current.window = window.scrollY || 0;
    } else if (effectiveViewMode === 'list') {
      const wrap = listWrapRef.current;
      if (wrap) {
        wrap.scrollTop = pending.list || 0;
        scrollRef.current.list = wrap.scrollTop;
      }
    } else if (effectiveViewMode === 'grid' && bodyRef.current) {
      bodyRef.current.scrollTop = pending.body || 0;
      scrollRef.current.body = bodyRef.current.scrollTop;
    }
    // Restore happens once when the list mounts after returning from a detail page.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    if (!embedded) return undefined;
    const onScroll = () => { scrollRef.current.window = window.scrollY || 0; };
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, [embedded]);

  const handleBodyScroll = useCallback((e) => {
    scrollRef.current.body = e.currentTarget.scrollTop;
  }, []);

  const handleListScroll = useCallback((e) => {
    scrollRef.current.list = e.currentTarget.scrollTop;
  }, []);

  useEffect(() => {
    if (!isGridMode) return;
    const pages = gridPagesRef.current;
    const maxPage = pages.size ? Math.max(...pages.keys()) : 0;
    if (page === 1 || !maxPage || page > maxPage + 1 || manualPageRef.current) {
      pages.clear();
    }
    pages.set(page, items);
    setGridItems(flattenGridPages(pages));
    awaitingResetRef.current = false;
    manualPageRef.current = false;
    loadingMoreRef.current = false;
    setLoadingMore(false);
  // Only merge when the fetched items actually change; page updates before data arrives.
  // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [items]);

  const persistStateRef = useRef(null);
  persistStateRef.current = () => {
    const state = {
      page: latestPageRef.current.page,
      scroll: { ...scrollRef.current },
    };
    if (isGridMode) {
      state.pages = [...gridPagesRef.current.entries()];
    }
    saveViewState(stateKey, state);
  };

  useEffect(() => () => {
    if (persistStateRef.current) persistStateRef.current();
  }, []);

  const displayItems = isGridMode ? gridItems : items;

  const loadNextPage = useCallback(() => {
    if (!isGridMode || loadingMoreRef.current || awaitingResetRef.current) return;
    if (!onPageChange || page >= totalPages) return;
    loadingMoreRef.current = true;
    setLoadingMore(true);
    onPageChange(page + 1);
  }, [isGridMode, onPageChange, page, totalPages]);

  const handleManualPageChange = useCallback((nextPage) => {
    if (!onPageChange || nextPage === page) return;
    manualPageRef.current = true;
    awaitingResetRef.current = true;
    loadingMoreRef.current = false;
    scrollRef.current.body = 0;
    scrollRef.current.list = 0;
    setLoadingMore(false);
    if (bodyRef.current) bodyRef.current.scrollTop = 0;
    if (listWrapRef.current) listWrapRef.current.scrollTop = 0;
    onPageChange(nextPage);
  }, [onPageChange, page]);

  useEffect(() => {
    if (!isGridMode || page >= totalPages) return undefined;
    const sentinel = sentinelRef.current;
    if (!sentinel) return undefined;
    const root = embedded ? null : sentinel.closest('.page-layout-body');
    const observer = new IntersectionObserver((entries) => {
      if (entries.some((entry) => entry.isIntersecting)) loadNextPage();
    }, { root, rootMargin: '0px 0px 120px 0px', threshold: 0.01 });
    observer.observe(sentinel);
    return () => observer.disconnect();
  }, [isGridMode, embedded, page, totalPages, loadNextPage, displayItems.length]);

  // Full-page sphere mode: hide page chrome; reveal each area only while the
  // pointer hovers over that area (header / search bar / pagination).
  useEffect(() => {
    if (!isSphereFullPage) return undefined;
    const body = document.body;
    body.classList.add('sphere-immersive');
    const touchOnly = navigator.maxTouchPoints > 0
      && !window.matchMedia('(hover: hover) and (pointer: fine)').matches;
    if (touchOnly) body.classList.add('sphere-touch');
    const zoneClasses = [
      'sphere-header-visible',
      'sphere-top-visible',
      'sphere-pagination-visible',
    ];
    const clearZones = () => zoneClasses.forEach((cls) => body.classList.remove(cls));

    const pointIn = (el, x, y, pad = 0) => {
      if (!el) return false;
      const r = el.getBoundingClientRect();
      if (!r.width || !r.height) return false;
      return x >= r.left - pad && x <= r.right + pad
        && y >= r.top - pad && y <= r.bottom + pad;
    };

    const activeIn = (selector) => {
      const active = document.activeElement;
      if (!active || !active.closest || !active.closest(selector)) return false;
      try {
        return active.matches(':focus-visible');
      } catch {
        return true;
      }
    };

    const updateZones = (x, y) => {
      if (touchOnly) return;

      const nav = document.querySelector('.nav');
      const menuRects = Array.from(
        document.querySelectorAll('.nav-mobile-menu.open, .nav-user-menu-dropdown')
      );
      const headerVisible = pointIn(nav, x, y, 6)
        || menuRects.some((el) => pointIn(el, x, y, 4))
        || activeIn('.nav, .nav-mobile-menu, .nav-user-menu-dropdown');

      const top = document.querySelector('.page-layout-top');
      const toolbar = top && top.querySelector('.toolbar');
      const topVisible = top && (
        (body.classList.contains('sphere-top-visible')
          ? pointIn(top, x, y, 4)
          : pointIn(toolbar, x, y, 12))
        || activeIn('.page-layout-top')
      );

      const pagination = document.querySelector('.page-layout-pagination');
      const pager = pagination ? (pagination.querySelector('.pagination') || pagination) : null;
      const paginationVisible = pointIn(pager, x, y, 10)
        || activeIn('.page-layout-pagination');

      body.classList.toggle('sphere-header-visible', headerVisible);
      body.classList.toggle('sphere-top-visible', !!topVisible);
      body.classList.toggle('sphere-pagination-visible', paginationVisible);
    };

    const onPointerMove = (event) => {
      if (event.pointerType === 'touch') return;
      if (!touchOnly) body.classList.remove('sphere-touch');
      updateZones(event.clientX, event.clientY);
    };
    const onPointerDown = (event) => {
      if (event.pointerType === 'touch') {
        body.classList.add('sphere-touch');
        return;
      }
      if (!touchOnly) body.classList.remove('sphere-touch');
      updateZones(event.clientX, event.clientY);
    };
    const onLeave = () => clearZones();

    window.addEventListener('pointermove', onPointerMove, { passive: true });
    window.addEventListener('pointerdown', onPointerDown, { passive: true });
    document.documentElement.addEventListener('mouseleave', onLeave);
    window.addEventListener('blur', onLeave);

    return () => {
      clearZones();
      window.removeEventListener('pointermove', onPointerMove);
      window.removeEventListener('pointerdown', onPointerDown);
      document.documentElement.removeEventListener('mouseleave', onLeave);
      window.removeEventListener('blur', onLeave);
      body.classList.remove('sphere-immersive', 'sphere-touch');
    };
  }, [isSphereFullPage]);

  const gridClass = columns === 'auto'
    ? 'page-layout-grid-auto'
    : `page-layout-grid page-layout-grid-cols-${columns}`;

  const handleKeyDown = (e) => {
    if (e.key === 'Enter' && onSearch) onSearch();
  };

  const handleGoToPage = () => {
    const n = Math.min(Math.max(parseInt(goToPage) || 1, 1), totalPages);
    handleManualPageChange(n);
    setGoToPage('');
  };

  const pages = useMemo(() => {
    const result = [];
    const s = Math.max(1, page - 2);
    const e = Math.min(totalPages, page + 2);
    for (let i = s; i <= e; i++) result.push(i);
    return result;
  }, [page, totalPages]);

  const topContent = (
    <>
      {!embedded && (
        <div className="page-layout-header">
          <h1 className="section-heading">{title}</h1>
          {createButton}
        </div>
      )}

      {/* Toolbar */}
        <div className="toolbar">
          {/* Search */}
          {onSearch && (
            <div className="toolbar-search">
              <div className="toolbar-search-row">
                <input
                  className="toolbar-search-input"
                  placeholder={searchPlaceholder || t('common.searchPlaceholder')}
                  value={searchValue}
                  onChange={(e) => onSearchChange(e.target.value)}
                  onKeyDown={handleKeyDown}
                />
                <button className="btn-pill-link" onClick={onSearch}>
                  {t('common.search')}
                </button>
                {extraSearchSlot}
              </div>
            </div>
          )}

          {/* Sort & limit & layout controls */}
          <div className="toolbar-actions">
            {sortOptions.length > 0 && (
              <label className="control-label">
                <span className="control-label-text">{t('common.sort')}</span>
                <select value={sortBy} onChange={(e) => onSort(e.target.value)}>
                  {sortOptions.map((o) => (
                    <option key={o.value} value={o.value}>{o.label}</option>
                  ))}
                </select>
              </label>
            )}
            {onLimitChange && (
              <label className="control-label">
                <span className="control-label-text">{t('common.perPage')}</span>
                <select
                  value={limit}
                  onChange={(e) => {
                    const v = parseInt(e.target.value);
                    onLimitChange(v);
                  }}
                >
                  {limitOptions.map((n) => (
                    <option key={n} value={n}>{n}</option>
                  ))}
                </select>
              </label>
            )}

            {/* Column selector */}
            {effectiveViewMode !== 'sphere' && (
              <label className="control-label">
                <span className="control-label-text">Cols</span>
                <select
                  value={columns}
                  onChange={(e) => updatePrefs({ columns: e.target.value })}
                >
                  {COLUMN_OPTIONS.map((o) => (
                    <option key={o.value} value={o.value}>{o.label}</option>
                  ))}
                </select>
              </label>
            )}

            {/* View mode toggle */}
            <button
              className={`btn-pill-link view-toggle ${effectiveViewMode !== 'grid' ? 'active' : ''}`}
              onClick={() => updatePrefs({ viewMode: nextViewMode })}
              title={`Switch to ${nextViewMode} view`}
            >
              {nextViewMode === 'list' ? '☰' : nextViewMode === 'sphere' ? '◍' : '▦'}
            </button>
          </div>

          {/* Page info */}
          <div className="toolbar-info">
            {t('common.page')} {page} {t('common.of')} {totalPages} {t('common.total')}({totalItems})
          </div>
        </div>

        {/* Extra toolbar slot (e.g. advanced filters, tag badges) */}
        {extraToolbar}
    </>
  );

  const itemsContent = (
    <>
        {/* Items */}
        {effectiveViewMode === 'sphere' && sphereView ? (
          items.length === 0 ? (
            <div className="empty-state">No items found.</div>
          ) : (
            sphereView
          )
        ) : viewMode === 'list' && listColumns ? (
          <>
            {items.length === 0 ? (
              <div className="empty-state">No items found.</div>
            ) : (
              <div ref={listWrapRef} onScroll={handleListScroll} className="list-table-wrap">
                <table className="list-table">
                  <thead>
                    <tr>
                      {listColumns.map((col, i) => (
                        <th key={i}>{col}</th>
                      ))}
                    </tr>
                  </thead>
                  <tbody>
                    {items.map((item) => renderItem(item, 'list', columns))}
                  </tbody>
                </table>
              </div>
            )}
          </>
        ) : (
          <>
            <div className={gridClass}>
              {displayItems.length === 0 ? (
                <div className="empty-state">No items found.</div>
              ) : (
                displayItems.map((item) => renderItem(item, 'grid', columns))
              )}
            </div>
            {isGridMode && displayItems.length > 0 && (page < totalPages || loadingMore) && (
              <div ref={sentinelRef} className="page-layout-sentinel" aria-live="polite">
                {loadingMore ? t('common.loading') : null}
              </div>
            )}
          </>
        )}
    </>
  );

  const paginationContent = totalPages > 1 ? (
          <div className="pagination">
            <div className="pagination-links">
              {page > 1 && (
                <>
                  <button className="btn-pill-link" onClick={() => handleManualPageChange(1)}>
                    {t('common.first')}
                  </button>
                  <button className="btn-pill-link" onClick={() => handleManualPageChange(page - 1)}>
                    {t('common.previous')}
                  </button>
                </>
              )}
              {pages.map((i) => (
                <button
                  key={i}
                  className={`btn-pill-link ${i === page ? 'active' : ''}`}
                  onClick={() => handleManualPageChange(i)}
                >
                  {i}
                </button>
              ))}
              {page < totalPages && (
                <>
                  <button className="btn-pill-link" onClick={() => handleManualPageChange(page + 1)}>
                    {t('common.next')}
                  </button>
                  <button className="btn-pill-link" onClick={() => handleManualPageChange(totalPages)}>
                    {t('common.last')}
                  </button>
                </>
              )}
            </div>
            <div className="pagination-input">
              <input
                type="number"
                min="1"
                max={totalPages}
                value={goToPage}
                onChange={(e) => setGoToPage(e.target.value)}
                onKeyDown={(e) => { if (e.key === 'Enter') handleGoToPage(); }}
              />
              <button className="btn-pill-link" onClick={handleGoToPage}>
                {t('common.goToPage')}
              </button>
            </div>
          </div>
  ) : null;

  if (embedded) {
    return (
      <>
        {topContent}
        {itemsContent}
        {paginationContent}
      </>
    );
  }

  return (
    <section className={`section light page-layout-page${isSphereFullPage ? ' page-layout-page--sphere' : ''}`}>
      <div className="container page-layout-shell">
        <div className="page-layout-top">
          {topContent}
        </div>
        <div ref={bodyRef} onScroll={handleBodyScroll} className={`page-layout-body${effectiveViewMode === 'list' ? ' page-layout-body--list' : ''}`}>
          {itemsContent}
        </div>
        {paginationContent && (
          <div className="page-layout-pagination">
            {paginationContent}
          </div>
        )}
      </div>
    </section>
  );
}
