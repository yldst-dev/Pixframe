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
  placement?: 'center' | 'bottom' | 'full';
  initialFocusRef?: React.RefObject<HTMLElement | null>;
}

const BACKDROP_CLASSES = {
  center: 'items-center justify-center p-4',
  bottom: 'items-end justify-center',
  full: 'flex-col justify-end pt-[calc(env(safe-area-inset-top)+2.5rem)]',
};

const PANEL_CLASSES = {
  center: 'max-h-[calc(100dvh-2rem)] border',
  bottom: 'pf-sheet-in max-h-[90dvh] border-x border-t pb-[env(safe-area-inset-bottom)]',
  full: 'pf-sheet-in min-h-0 flex-1 border-t pb-[env(safe-area-inset-bottom)] pl-[env(safe-area-inset-left)] pr-[env(safe-area-inset-right)]',
};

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

const Dialog: React.FC<DialogProps> = ({ isOpen, onClose, title, children, className = '', bodyClassName = 'overflow-y-auto overscroll-contain p-4', closeOnBackdropClick = false, hideCloseButton = false, placement = 'center', initialFocusRef }) => {
  const { t } = useTranslation();
  const dialogId = useId();
  const titleId = `${dialogId}-title`;
  const panelRef = useRef<HTMLDivElement>(null);
  const isBackdropPressRef = useRef(false);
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

  const widthClass = placement === 'full' ? '' : /(^|\s)max-w-/.test(className) ? '' : placement === 'bottom' ? 'max-w-lg' : 'max-w-md';

  return createPortal(
    <div
      className={`pf-fade-in fixed inset-0 z-50 flex bg-foreground/40 ${BACKDROP_CLASSES[placement]}`}
      onPointerDown={(event) => {
        isBackdropPressRef.current = event.target === event.currentTarget;
      }}
      onClick={(event) => {
        const isBackdropTap = isBackdropPressRef.current && event.target === event.currentTarget;
        isBackdropPressRef.current = false;
        if (closeOnBackdropClick && isBackdropTap) onCloseRef.current();
      }}
    >
      <div
        ref={panelRef}
        role="dialog"
        aria-modal="true"
        aria-labelledby={title ? titleId : undefined}
        tabIndex={-1}
        className={`flex w-full flex-col overflow-hidden border-border bg-background text-foreground shadow-sm focus:outline-none ${PANEL_CLASSES[placement]} ${widthClass} ${className}`}
      >
        <div className="flex min-h-12 shrink-0 items-center justify-between gap-2 border-b border-border py-0.5 pl-4 pr-1">
          <h2 id={titleId} className={`min-w-0 truncate font-semibold ${placement === 'full' ? 'text-[14px] leading-5' : 'text-[20px] leading-7'}`}>
            {title}
          </h2>
          {!hideCloseButton && (
            <IconButton variant="ghost" size="sm" onClick={onClose} aria-label={t('close', 'Close')}>
              <IoClose size={18} aria-hidden="true" />
            </IconButton>
          )}
        </div>
        <div className={`min-h-0 flex-1 ${bodyClassName}`}>{children}</div>
      </div>
    </div>,
    document.body,
  );
};

export default Dialog;
