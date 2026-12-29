import { useCallback, useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { IoClose } from 'react-icons/io5';
import { ToastDetail, subscribeToast } from '../../core/toast';

const MAX_VISIBLE_TOASTS = 3;

const Toast = ({ toast, onDismiss }: { toast: ToastDetail; onDismiss: (id: string) => void }) => {
  const { t } = useTranslation();
  const [isPaused, setIsPaused] = useState(false);
  const { id, durationMs } = toast;

  useEffect(() => {
    if (isPaused) return;
    const timer = setTimeout(() => onDismiss(id), durationMs);
    return () => clearTimeout(timer);
  }, [durationMs, id, isPaused, onDismiss]);

  return (
    <div
      onPointerDown={() => setIsPaused(true)}
      onPointerUp={() => setIsPaused(false)}
      onPointerCancel={() => setIsPaused(false)}
      onFocus={() => setIsPaused(true)}
      onBlur={() => setIsPaused(false)}
      className={`pf-fade-in pointer-events-auto flex w-full max-w-md items-start gap-3 border py-3 pl-4 pr-1 text-[13px] leading-5 shadow-sm ${
        toast.variant === 'error' ? 'border-destructive bg-destructive text-destructive-foreground' : 'border-foreground bg-foreground text-background'
      }`}
    >
      <p className="min-w-0 flex-1 whitespace-pre-line break-words py-3">{toast.message}</p>
      <button
        type="button"
        onClick={() => onDismiss(id)}
        aria-label={t('toast.dismiss', 'Dismiss notification')}
        className="-my-1 inline-flex h-11 w-11 shrink-0 items-center justify-center border border-transparent opacity-80 transition-opacity duration-150 ease-out active:opacity-100 focus-visible:opacity-100 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-current"
      >
        <IoClose size={18} aria-hidden="true" />
      </button>
    </div>
  );
};

const ToastHost = () => {
  const { t } = useTranslation();
  const [toasts, setToasts] = useState<ToastDetail[]>([]);

  useEffect(() => subscribeToast((toast) => setToasts((previous) => [...previous, toast].slice(-MAX_VISIBLE_TOASTS))), []);

  const dismiss = useCallback((id: string) => setToasts((previous) => previous.filter((toast) => toast.id !== id)), []);

  return (
    <div
      role="region"
      aria-live="polite"
      aria-label={t('toast.region-label', 'Notifications')}
      className="pointer-events-none fixed inset-x-0 bottom-[max(1rem,env(safe-area-inset-bottom))] z-[300] flex flex-col items-center gap-2 pl-[max(1rem,env(safe-area-inset-left))] pr-[max(1rem,env(safe-area-inset-right))]"
    >
      {toasts.map((toast) => (
        <Toast key={toast.id} toast={toast} onDismiss={dismiss} />
      ))}
    </div>
  );
};

export default ToastHost;
