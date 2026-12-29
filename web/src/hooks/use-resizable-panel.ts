import { useCallback, useEffect, useRef, useState } from 'react';
import type React from 'react';
import { SafeStorage } from '../utils/safe-storage';

const KEYBOARD_STEP = 16;

interface UseResizablePanelOptions {
  openKey: string;
  widthKey: string;
  defaultWidth: number;
  minWidth: number;
  maxWidth: number;
  side: 'left' | 'right';
  defaultOpen?: boolean;
}

export const useResizablePanel = ({ openKey, widthKey, defaultWidth, minWidth, maxWidth, side, defaultOpen = true }: UseResizablePanelOptions) => {
  const clampWidth = useCallback((value: number) => Math.min(maxWidth, Math.max(minWidth, Number.isFinite(value) ? value : defaultWidth)), [defaultWidth, maxWidth, minWidth]);

  const [isOpen, setIsOpen] = useState(() => SafeStorage.getBooleanItem(openKey, defaultOpen));
  const [width, setWidth] = useState(() => clampWidth(SafeStorage.getNumberItem(widthKey, defaultWidth)));
  const panelRef = useRef<HTMLElement | null>(null);
  const liveWidthRef = useRef(width);
  const stopDraggingRef = useRef<(() => void) | null>(null);
  const direction = side === 'left' ? 1 : -1;

  useEffect(() => {
    SafeStorage.setBooleanItem(openKey, isOpen);
  }, [isOpen, openKey]);

  useEffect(() => {
    liveWidthRef.current = width;
    SafeStorage.setNumberItem(widthKey, width);
  }, [width, widthKey]);

  useEffect(() => () => stopDraggingRef.current?.(), []);

  const toggle = useCallback(() => setIsOpen((current) => !current), []);
  const resetWidth = useCallback(() => setWidth(defaultWidth), [defaultWidth]);

  const handlePointerDown = useCallback(
    (event: React.PointerEvent<HTMLElement>) => {
      if (event.button !== 0) return;
      event.preventDefault();

      const startX = event.clientX;
      const startWidth = panelRef.current?.getBoundingClientRect().width ?? liveWidthRef.current;

      const handleMove = (moveEvent: PointerEvent) => {
        const next = clampWidth(startWidth + (moveEvent.clientX - startX) * direction);
        liveWidthRef.current = next;
        if (panelRef.current) panelRef.current.style.width = `${next}px`;
      };

      const stop = () => {
        window.removeEventListener('pointermove', handleMove);
        window.removeEventListener('pointerup', handleEnd);
        window.removeEventListener('pointercancel', handleEnd);
        document.body.style.removeProperty('cursor');
        document.body.style.removeProperty('user-select');
        stopDraggingRef.current = null;
      };

      function handleEnd() {
        stop();
        setWidth(liveWidthRef.current);
      }

      document.body.style.cursor = 'col-resize';
      document.body.style.userSelect = 'none';
      window.addEventListener('pointermove', handleMove);
      window.addEventListener('pointerup', handleEnd);
      window.addEventListener('pointercancel', handleEnd);
      stopDraggingRef.current = stop;
    },
    [clampWidth, direction],
  );

  const handleKeyDown = useCallback(
    (event: React.KeyboardEvent<HTMLElement>) => {
      if (event.key === 'ArrowRight' || event.key === 'ArrowLeft') {
        const sign = event.key === 'ArrowRight' ? 1 : -1;
        setWidth((current) => clampWidth(current + sign * direction * KEYBOARD_STEP));
      } else if (event.key === 'Home') {
        resetWidth();
      } else if (event.key === 'End') {
        setWidth(maxWidth);
      } else {
        return;
      }

      event.preventDefault();
    },
    [clampWidth, direction, maxWidth, resetWidth],
  );

  return {
    isOpen,
    setIsOpen,
    toggle,
    width,
    panelRef,
    handleProps: {
      onPointerDown: handlePointerDown,
      onKeyDown: handleKeyDown,
      onDoubleClick: resetWidth,
      'aria-valuenow': width,
      'aria-valuemin': minWidth,
      'aria-valuemax': maxWidth,
    },
  };
};
