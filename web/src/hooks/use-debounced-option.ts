import { useCallback, useEffect, useMemo, useRef } from 'react';

interface PendingEdit<T> {
  value: T;
  timer: ReturnType<typeof setTimeout>;
}

export interface DebouncedOption<T> {
  schedule: (key: string, value: T) => void;
  flush: () => void;
  cancel: () => void;
}

export const useDebouncedOption = <T>(commit: (key: string, value: T) => void, delayMs = 300): DebouncedOption<T> => {
  const commitRef = useRef(commit);
  const pendingRef = useRef(new Map<string, PendingEdit<T>>());

  useEffect(() => {
    commitRef.current = commit;
  }, [commit]);

  const schedule = useCallback(
    (key: string, value: T) => {
      const pending = pendingRef.current;
      const existing = pending.get(key);
      if (existing) clearTimeout(existing.timer);
      const timer = setTimeout(() => {
        pending.delete(key);
        commitRef.current(key, value);
      }, delayMs);
      pending.set(key, { value, timer });
    },
    [delayMs]
  );

  const flush = useCallback(() => {
    const pending = pendingRef.current;
    const entries = Array.from(pending.entries());
    pending.clear();
    entries.forEach(([key, edit]) => {
      clearTimeout(edit.timer);
      commitRef.current(key, edit.value);
    });
  }, []);

  const cancel = useCallback(() => {
    const pending = pendingRef.current;
    pending.forEach((edit) => clearTimeout(edit.timer));
    pending.clear();
  }, []);

  useEffect(() => flush, [flush]);

  return useMemo(() => ({ schedule, flush, cancel }), [schedule, flush, cancel]);
};
