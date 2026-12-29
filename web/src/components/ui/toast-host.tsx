import React, { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { IoClose } from 'react-icons/io5';
import { dismissToast, useToastStore, type ToastItem as ToastData } from '../../stores/toast-store';

const Toast: React.FC<{ toast: ToastData }> = ({ toast }) => {
  const { t } = useTranslation();
  const [isPaused, setIsPaused] = useState(false);
  const { id, durationMs } = toast;

  useEffect(() => {
    if (isPaused) return;
    const timer = setTimeout(() => dismissToast(id), durationMs);
    return () => clearTimeout(timer);
  }, [durationMs, id, isPaused]);

  return (
    <div
      onMouseEnter={() => setIsPaused(true)}
      onMouseLeave={() => setIsPaused(false)}
      onFocus={() => setIsPaused(true)}
      onBlur={() => setIsPaused(false)}
      className={`pf-fade-in pointer-events-auto flex w-full max-w-md items-start gap-3 border py-3 pl-4 pr-2 text-[13px] leading-5 shadow-sm ${
        toast.variant === 'error' ? 'border-destructive bg-destructive text-destructive-foreground' : 'border-foreground bg-foreground text-background'
      }`}
    >
      <p className="min-w-0 flex-1 whitespace-pre-line break-words pt-1">{toast.message}</p>
      <button
        type="button"
        onClick={() => dismissToast(id)}
        aria-label={t('toast.dismiss', 'Dismiss notification')}
        className="inline-flex h-8 w-8 shrink-0 items-center justify-center border border-transparent opacity-80 transition-opacity duration-150 ease-out hover:opacity-100 focus-visible:opacity-100 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-current"
      >
        <IoClose size={16} />
      </button>
    </div>
  );
};

const ToastHost: React.FC = () => {
  const { t } = useTranslation();
  const toasts = useToastStore((state) => state.toasts);

  return (
    <div role="region" aria-live="polite" aria-label={t('toast.region-label', 'Notifications')} className="pointer-events-none fixed inset-x-0 bottom-[max(1rem,env(safe-area-inset-bottom))] z-[300] flex flex-col items-center gap-2 px-4">
      {toasts.map((toast) => (
        <Toast key={toast.id} toast={toast} />
      ))}
    </div>
  );
};

export default ToastHost;
