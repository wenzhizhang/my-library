import { useEffect, useRef, useState } from 'react';

const VIEWPORT_MARGIN = 4;
const DRAG_THRESHOLD = 4;

function clampToViewport(x, y, width, height) {
  const maxX = Math.max(VIEWPORT_MARGIN, window.innerWidth - width - VIEWPORT_MARGIN);
  const maxY = Math.max(VIEWPORT_MARGIN, window.innerHeight - height - VIEWPORT_MARGIN);
  return {
    x: Math.min(Math.max(x, VIEWPORT_MARGIN), maxX),
    y: Math.min(Math.max(y, VIEWPORT_MARGIN), maxY),
  };
}

function elementSize(el) {
  const rect = el.getBoundingClientRect();
  return {
    width: el.offsetWidth || rect.width,
    height: el.offsetHeight || rect.height,
  };
}

export default function useDraggable({
  targetRef,
  active = true,
  resizeKey,
  ignoreSelector = '',
  preventDefaultOnStart = false,
  suppressClick = false,
  onStart,
}) {
  const dragRef = useRef(null);
  const suppressClickRef = useRef(false);
  const [position, setPosition] = useState(null);
  const [dragging, setDragging] = useState(false);
  const hasPosition = position !== null;

  useEffect(() => {
    if (!active || !hasPosition) return undefined;
    const clamp = () => {
      const el = targetRef.current;
      if (!el) return;
      const { width, height } = elementSize(el);
      setPosition((current) => {
        if (!current) return current;
        const next = clampToViewport(current.x, current.y, width, height);
        return next.x === current.x && next.y === current.y ? current : next;
      });
    };
    clamp();
    window.addEventListener('resize', clamp);
    return () => window.removeEventListener('resize', clamp);
  }, [active, hasPosition, targetRef, resizeKey]);

  const onPointerDown = (event) => {
    if (event.pointerType === 'mouse' && event.button !== 0) return;
    if (ignoreSelector && event.target.closest?.(ignoreSelector)) return;
    const el = targetRef.current;
    if (!el) return;
    const rect = el.getBoundingClientRect();
    const { width, height } = elementSize(el);
    suppressClickRef.current = false;
    dragRef.current = {
      pointerId: event.pointerId,
      startX: event.clientX,
      startY: event.clientY,
      originX: rect.left,
      originY: rect.top,
      width,
      height,
      moved: false,
    };
    onStart?.();
    if (preventDefaultOnStart) event.preventDefault();
    event.currentTarget.setPointerCapture?.(event.pointerId);
  };

  const onPointerMove = (event) => {
    const drag = dragRef.current;
    if (!drag || drag.pointerId !== event.pointerId) return;
    const dx = event.clientX - drag.startX;
    const dy = event.clientY - drag.startY;
    if (!drag.moved && Math.hypot(dx, dy) < DRAG_THRESHOLD) return;
    drag.moved = true;
    if (suppressClick) suppressClickRef.current = true;
    if (!dragging) setDragging(true);
    setPosition(
      clampToViewport(drag.originX + dx, drag.originY + dy, drag.width, drag.height)
    );
    event.preventDefault();
  };

  const onPointerUp = (event) => {
    const drag = dragRef.current;
    if (!drag || drag.pointerId !== event.pointerId) return;
    dragRef.current = null;
    setDragging(false);
    if (event.currentTarget.hasPointerCapture?.(event.pointerId)) {
      event.currentTarget.releasePointerCapture(event.pointerId);
    }
  };

  const consumeSuppressedClick = () => {
    if (!suppressClickRef.current) return false;
    suppressClickRef.current = false;
    return true;
  };

  return {
    hasPosition,
    position,
    dragging,
    consumeSuppressedClick,
    dragHandlers: {
      onPointerDown,
      onPointerMove,
      onPointerUp,
      onPointerCancel: onPointerUp,
    },
  };
}
