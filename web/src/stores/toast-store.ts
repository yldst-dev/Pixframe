import { create } from 'zustand';

export type ToastVariant = 'default' | 'error';

export interface ToastItem {
  id: number;
  message: string;
  variant: ToastVariant;
  durationMs: number;
}

export interface ToastInput {
  message: string;
  variant?: ToastVariant;
  durationMs?: number;
}

interface ToastState {
  toasts: ToastItem[];
  push: (input: ToastInput) => number;
  dismiss: (id: number) => void;
}

const DEFAULT_DURATION_MS = 4000;
const MAX_VISIBLE_TOASTS = 3;

let nextToastId = 1;

export const useToastStore = create<ToastState>((set) => ({
  toasts: [],
  push: ({ message, variant = 'default', durationMs = DEFAULT_DURATION_MS }) => {
    const id = nextToastId++;
    set((state) => ({ toasts: [...state.toasts, { id, message, variant, durationMs }].slice(-MAX_VISIBLE_TOASTS) }));
    return id;
  },
  dismiss: (id) => set((state) => ({ toasts: state.toasts.filter((toast) => toast.id !== id) })),
}));

export const showToast = (input: ToastInput): number => useToastStore.getState().push(input);

export const dismissToast = (id: number): void => useToastStore.getState().dismiss(id);

const MAX_NAME_LENGTH = 28;
const MAX_LISTED_NAMES = 2;

export const truncateFileName = (name: string): string => (name.length <= MAX_NAME_LENGTH ? name : `${name.slice(0, 14)}…${name.slice(-12)}`);

export const summarizeNames = (names: string[], formatMore: (count: number) => string): string => {
  const listed = names.slice(0, MAX_LISTED_NAMES).join(', ');
  const remaining = names.length - MAX_LISTED_NAMES;
  return remaining > 0 ? `${listed} ${formatMore(remaining)}` : listed;
};
