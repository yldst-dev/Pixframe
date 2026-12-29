export type ToastVariant = 'default' | 'error';

export interface ToastDetail {
  id: string;
  message: string;
  variant: ToastVariant;
  durationMs: number;
}

interface ToastInput {
  message: string;
  variant?: ToastVariant;
  durationMs?: number;
}

const TOAST_EVENT_NAME = 'pixframe:toast';
const DEFAULT_DURATION_MS = 4000;
const MAX_NAME_LENGTH = 28;
const MAX_LISTED_NAMES = 2;

let toastSequence = 0;

export function showToast(input: string | ToastInput): void {
  if (typeof window === 'undefined') return;

  const payload = typeof input === 'string' ? { message: input } : input;
  toastSequence += 1;
  const detail: ToastDetail = {
    id: `toast-${toastSequence}`,
    message: payload.message,
    variant: payload.variant ?? 'default',
    durationMs: payload.durationMs ?? DEFAULT_DURATION_MS,
  };

  window.dispatchEvent(new CustomEvent<ToastDetail>(TOAST_EVENT_NAME, { detail }));
}

export function subscribeToast(listener: (detail: ToastDetail) => void): () => void {
  const handler = (event: Event) => {
    listener((event as CustomEvent<ToastDetail>).detail);
  };

  window.addEventListener(TOAST_EVENT_NAME, handler);
  return () => window.removeEventListener(TOAST_EVENT_NAME, handler);
}

export const truncateFileName = (name: string): string => (name.length <= MAX_NAME_LENGTH ? name : `${name.slice(0, 14)}…${name.slice(-12)}`);

export const summarizeNames = (names: string[], formatMore: (count: number) => string): string => {
  const listed = names.slice(0, MAX_LISTED_NAMES).join(', ');
  const remaining = names.length - MAX_LISTED_NAMES;
  return remaining > 0 ? `${listed} ${formatMore(remaining)}` : listed;
};
