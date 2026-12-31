import React, { useCallback, useEffect, useRef, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';

import { useTranslation } from 'react-i18next';

import { useAuth } from '../AuthContext';

import { isAuthPath } from '../authRoutes';
import { LIBRARY_PATH } from '../config';
import { openLastBookListPage } from './bookListNavigation';
import MessageList from './assistant/MessageList';
import CandidateList from './assistant/CandidateList';
import DraftCard from './assistant/DraftCard';
import useAssistantChat from './assistant/useAssistantChat';
import usePageContext from '../hooks/usePageContext';
import useSleepingFox from '../hooks/useSleepingFox';
import useDraggable from '../hooks/useDraggable';
import './Assistant.css';

// Animated fox in three sizes. The trigger is the smallest element, the
// dialog avatar is the largest, and every <img> gets a 2x source.
const FOX_1X = '/images/logo/fox_180p.gif';
const FOX_2X = '/images/logo/fox_360p.gif';
const FOX_3X = '/images/logo/fox_720p.gif';
const FOX_SLEEP_1X = '/images/logo/fox_sleep_180x240_256.webp';
const FOX_SLEEP_2X = '/images/logo/fox_sleep_360x480_256.webp';
const FOX_SLEEP_3X = '/images/logo/fox_sleep_720x960_256.webp';

export default function Assistant({ active = false, summonToken = 0, onRest }) {
  const navigate = useNavigate();
  const pageContext = usePageContext();
  const [pageContextPending, setPageContextPending] = useState(true);

  useEffect(() => {
    // A new detail page starts a fresh page-context window.
    setPageContextPending(true);
  }, [pageContext?.kind, pageContext?.id]);

  const chatContext = pageContextPending ? pageContext : null;
  const consumePageContext = useCallback(() => setPageContextPending(false), []);
  const location = useLocation();
  const { t } = useTranslation();
  const { isAuthenticated } = useAuth();

  const handleBookCreated = useCallback(
    (book) => openLastBookListPage(navigate, book),
    [navigate]
  );

  const {
    messages,
    loading,
    draft,
    candidates,
    committing,
    send,
    commitDraft,
    cancelDraft,
    updateDraftField,
    chooseCandidate,
    fillMissing,
    reset,
  } = useAssistantChat(
    chatContext,
    consumePageContext,
    isAuthenticated,
    handleBookCreated
  );
  const { sleeping, touch } = useSleepingFox();
  const [open, setOpen] = useState(false);
  const [input, setInput] = useState('');
  const [quotedBook, setQuotedBook] = useState(null);
  const inputRef = useRef(null);
  const listRef = useRef(null);
  const triggerRef = useRef(null);
  const panelRef = useRef(null);

  const triggerDrag = useDraggable({
    targetRef: triggerRef,
    active,
    resizeKey: sleeping,
    suppressClick: true,
    onStart: touch,
  });
  const panelDrag = useDraggable({
    targetRef: panelRef,
    active,
    ignoreSelector: 'button, a, input, textarea, select, .assistant-messages',
    preventDefaultOnStart: true,
    onStart: touch,
  });

  useEffect(() => {
    if (!active) {
      setOpen(false);
      return;
    }
    if (summonToken > 0) setOpen(true);
  }, [active, summonToken]);

  useEffect(() => {
    if (open) inputRef.current?.focus();
  }, [open]);

  useEffect(() => {
    if (!open) return undefined;
    const onKey = (event) => {
      if (event.key === 'Escape') setOpen(false);
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [open]);

  useEffect(() => {
    const list = listRef.current;
    if (list) list.scrollTop = list.scrollHeight;
  }, [messages, loading]);

  const onAuthPage = isAuthPath(location.pathname);
  if (!active || onAuthPage) return null;

  const submit = (question) => {
    const query = (question ?? input).trim();
    if (!query || loading) return;
    touch();
    setInput('');
    send(query, quotedBook ? { focusBookId: quotedBook.book_id } : undefined);
    setQuotedBook(null);
  };

  const quoteBook = (book) => {
    touch();
    setQuotedBook(book);
    inputRef.current?.focus();
  };

  const fillExample = (example) => {
    touch();
    setInput(example);
    inputRef.current?.focus();
  };

  const newChat = () => {
    touch();
    setPageContextPending(true);
    reset();
    setInput('');
    inputRef.current?.focus();
  };

  const rest = () => {
    setOpen(false);
    onRest?.();
  };

  const triggerClass = `assistant-trigger${triggerDrag.hasPosition ? ' has-position' : ''}${triggerDrag.dragging ? ' is-dragging' : ''}${open ? ' is-open' : ''}`;
  const triggerStyle = triggerDrag.hasPosition
    ? {
        '--assistant-x': `${triggerDrag.position.x}px`,
        '--assistant-y': `${triggerDrag.position.y}px`,
      }
    : undefined;
  const panelClass = `assistant-panel${open ? ' is-open' : ''}${panelDrag.hasPosition ? ' has-position' : ''}${panelDrag.dragging ? ' is-dragging' : ''}`;
  const panelStyle = panelDrag.hasPosition
    ? {
        '--assistant-panel-x': `${panelDrag.position.x}px`,
        '--assistant-panel-y': `${panelDrag.position.y}px`,
      }
    : undefined;
  const onKeyDown = (event) => {
    // Enter sends, Shift+Enter breaks the line, and an IME composition Enter
    // must not send a half-typed Chinese question.
    if (event.key === 'Enter' && !event.shiftKey && !event.nativeEvent.isComposing) {
      event.preventDefault();
      submit();
    }
  };

  return (
    <>
      <button
        ref={triggerRef}
        type="button"
        className={triggerClass}
        style={triggerStyle}
        aria-label={t('assistant.open')}
        aria-expanded={open}
        onClick={() => {
          if (triggerDrag.consumeSuppressedClick()) return;
          touch();
          setOpen(true);
        }}
        {...triggerDrag.dragHandlers}
        data-testid="assistant-trigger"
      >
        <img
          className={`assistant-trigger-img${sleeping ? ' is-sleeping' : ''}`}
          src={sleeping ? FOX_SLEEP_1X : FOX_1X}
          srcSet={
            sleeping
              ? `${FOX_SLEEP_1X} 1x, ${FOX_SLEEP_2X} 2x`
              : `${FOX_1X} 1x, ${FOX_2X} 2x`
          }
          alt=""
          aria-hidden="true"
        />
      </button>

      <section
        ref={panelRef}
        className={panelClass}
        style={panelStyle}
        {...panelDrag.dragHandlers}
        role="dialog"
        aria-label={t('assistant.title')}
        aria-hidden={!open}
        data-testid="assistant-panel"
      >
        <img
          className={`assistant-avatar${sleeping ? ' is-sleeping' : ''}`}
          src={sleeping ? FOX_SLEEP_2X : FOX_2X}
          srcSet={
            sleeping
              ? `${FOX_SLEEP_2X} 1x, ${FOX_SLEEP_3X} 2x`
              : `${FOX_2X} 1x, ${FOX_3X} 2x`
          }
          alt=""
          aria-hidden="true"
          data-testid="assistant-avatar"
        />

        <div className="assistant-body">
          <header
            className="assistant-header"
            data-testid="assistant-header"
          >
            <div className="assistant-title">
              <span>{t('assistant.title')}</span>
            </div>
            <div className="assistant-actions">
              <button
                type="button"
                className="assistant-action"
                onClick={rest}
                data-testid="assistant-rest"
              >
                {t('assistant.rest')}
              </button>
              <button
                type="button"
                className="assistant-action"
                onClick={newChat}
                data-testid="assistant-new"
              >
                {t('assistant.newChat')}
              </button>
              <button
                type="button"
                className="assistant-action assistant-close"
                onClick={() => setOpen(false)}
                aria-label={t('assistant.close')}
                data-testid="assistant-close"
              >
                ×
              </button>
            </div>
          </header>

          {pageContext && (
            <div className="assistant-context" data-testid="assistant-context">
              <span aria-hidden="true">◎</span>
              {pageContextPending
                ? t('assistant.pageAware', {
                    type: t(`assistant.page_${pageContext.kind}`),
                  })
                : t('assistant.pageAwareUsed', {
                    type: t(`assistant.page_${pageContext.kind}`),
                  })}
            </div>
          )}

          <MessageList
            messages={messages}
            loading={loading}
            listRef={listRef}
            onNavigate={() => setOpen(false)}
            onExample={fillExample}
            onMore={() => submit(t('assistant.moreRequest'))}
            onQuote={quoteBook}
          />

          {draft ? (
            <DraftCard
              draft={draft}
              candidates={candidates}
              committing={committing}
              onChange={updateDraftField}
              onCommit={commitDraft}
              onCancel={cancelDraft}
              onChooseCandidate={chooseCandidate}
              onFillMissing={fillMissing}
              onManual={() => {
                setOpen(false);
                navigate(`${LIBRARY_PATH}/books/create?isbn=${encodeURIComponent(draft.isbn)}`);
              }}
            />
          ) : candidates.length > 0 ? (
            <CandidateList candidates={candidates} onSelect={chooseCandidate} />
          ) : null}

          <form
            className="assistant-input"
            onSubmit={(event) => {
              event.preventDefault();
              submit();
            }}
          >
            {quotedBook && (
              <div className="assistant-quote" data-testid="assistant-quote">
                <span className="assistant-quote-label">
                  {t('assistant.quoted')}
                </span>
                <span className="assistant-quote-title">
                  {quotedBook.title_cn || quotedBook.title}
                </span>
                <button
                  type="button"
                  className="assistant-quote-remove"
                  onClick={() => setQuotedBook(null)}
                  aria-label={t('assistant.removeQuote')}
                  data-testid="assistant-quote-remove"
                >
                  ×
                </button>
              </div>
            )}
            <textarea
              ref={inputRef}
              rows={2}
              value={input}
              onChange={(event) => {
                touch();
                setInput(event.target.value);
              }}
              onKeyDown={onKeyDown}
              placeholder={t('assistant.placeholder')}
              aria-label={t('assistant.placeholder')}
              data-testid="assistant-input"
            />
            <button
              type="submit"
              className="assistant-send"
              disabled={!input.trim() || loading}
              aria-label={t('assistant.send')}
              data-testid="assistant-send"
            >
              ↑
            </button>
          </form>
          <p className="assistant-disclaimer">{t('assistant.disclaimer')}</p>
        </div>
      </section>
    </>
  );
}
