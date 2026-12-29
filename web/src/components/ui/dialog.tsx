import React, { useEffect, useId, useRef } from 'react';
import { createPortal } from 'react-dom';
import { useTranslation } from 'react-i18next';
import { IoClose } from 'react-icons/io5';
import IconButton from './icon-button';

interface DialogProps {
  isOpen: boolean;
  onClose: () => void;
  title?: string;
  children: React.ReactNode;
  className?: string;
  bodyClassName?: string;
  closeOnBackdropClick?: boolean;
  hideCloseButton?: boolean;
  initialFocusRef?: React.RefObject<HTMLElement | null>;
}

const FOCUSABLE_SELECTOR = 'a[href], button:not([disabled]), input:not([disabled]):not([type="hidden"]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])';

const openDialogIds: string[] = [];
let scrollLockCount = 0;
let overflowBeforeLock = '';

const lockScroll = () => {
  if (scrollLockCount === 0) {
    overflowBeforeLock = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
  }
  scrollLockCount += 1;
};

const unlockScroll = () => {
  scrollLockCount = Math.max(0, scrollLockCount - 1);
  if (scrollLockCount === 0) {
    document.body.style.overflow = overflowBeforeLock;
  }
};

const Dialog: React.FC<DialogProps> = ({ isOpen, onClose, title, children, className = '', bodyClassName = 'p-4', closeOnBackdropClick = false, hideCloseButton = false, initialFocusRef }) => {
  const { t } = useTranslation();
  const dialogId = useId();
  const titleId = `${dialogId}-title`;
  const panelRef = useRef<HTMLDivElement>(null);
  const onCloseRef = useRef(onClose);
  const initialFocusRefRef = useRef(initialFocusRef);

  useEffect(() => {
    onCloseRef.current = onClose;
    initialFocusRefRef.current = initialFocusRef;
  });

  useEffect(() => {
    if (!isOpen) return;

    const previouslyFocused = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    openDialogIds.push(dialogId);
    lockScroll();
    (initialFocusRefRef.current?.current ?? panelRef.current)?.focus();

    const handleKeyDown = (event: KeyboardEvent) => {
      if (openDialogIds[openDialogIds.length - 1] !== dialogId) return;

      if (event.key === 'Escape') {
        event.preventDefault();
        onCloseRef.current();
        return;
      }

      if (event.key !== 'Tab') return;

      const panel = panelRef.current;
      if (!panel) return;

      const focusable = Array.from(panel.querySelectorAll<HTMLElement>(FOCUSABLE_SELECTOR));
      if (focusable.length === 0) {
        event.preventDefault();
        panel.focus();
        return;
      }

      const first = focusable[0];
      const last = focusable[focusable.length - 1];
      const active = document.activeElement;
      const isOutside = !(active instanceof Node) || !panel.contains(active);

      if (event.shiftKey && (isOutside || active === first || active === panel)) {
        event.preventDefault();
        last.focus();
      } else if (!event.shiftKey && (isOutside || active === last)) {
        event.preventDefault();
        first.focus();
      }
    };

    document.addEventListener('keydown', handleKeyDown);

    return () => {
      document.removeEventListener('keydown', handleKeyDown);
      const index = openDialogIds.indexOf(dialogId);
      if (index !== -1) openDialogIds.splice(index, 1);
      unlockScroll();
      if (previouslyFocused?.isConnected) previouslyFocused.focus();
    };
  }, [dialogId, isOpen]);

  if (!isOpen) return null;

  const widthClass = /(^|\s)max-w-/.test(className) ? '' : 'max-w-md';

  return createPortal(
    <div
      className="pf-fade-in fixed inset-0 z-50 flex items-center justify-center bg-foreground/40 p-4"
      onMouseDown={(event) => {
        if (closeOnBackdropClick && event.target === event.currentTarget) onCloseRef.current();
      }}
    >
      <div
        ref={panelRef}
        role="dialog"
        aria-modal="true"
        aria-labelledby={title ? titleId : undefined}
        tabIndex={-1}
        className={`flex max-h-[calc(100dvh-2rem)] w-full flex-col overflow-hidden border border-border bg-background text-foreground shadow-sm focus:outline-none ${widthClass} ${className}`}
      >
        <div className="flex shrink-0 items-center justify-between gap-4 border-b border-border px-4 py-3">
          <h2 id={titleId} className="min-w-0 truncate text-[20px] font-semibold leading-7">
            {title}
          </h2>
          {!hideCloseButton && (
            <IconButton variant="ghost" size="sm" onClick={onClose} aria-label={t('close', 'Close')}>
              <IoClose size={18} />
            </IconButton>
          )}
        </div>
        <div className={`min-h-0 overflow-y-auto ${bodyClassName}`}>{children}</div>
      </div>
    </div>,
    document.body,
  );
};

export default Dialog;
