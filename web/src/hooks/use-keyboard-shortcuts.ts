import { useEffect, useRef } from 'react';

export interface ShortcutBinding {
  keys: string[];
  withModifier?: boolean;
  idleOnly?: boolean;
  allowRepeat?: boolean;
  run: (event: KeyboardEvent) => void;
}

interface UseKeyboardShortcutsOptions {
  enabled?: boolean;
}

const EDITABLE_SELECTOR = 'input, textarea, select, [contenteditable=""], [contenteditable="true"]';
const WIDGET_SELECTOR = '[role="slider"], [role="tab"], [role="tablist"], [role="radio"], [role="radiogroup"], [role="separator"], [role="spinbutton"], [role="combobox"], [role="menu"], [role="menuitem"]';

export const isEditableTarget = (target: EventTarget | null): boolean => target instanceof Element && target.closest(EDITABLE_SELECTOR) !== null;

const isWidgetTarget = (target: EventTarget | null): boolean => target instanceof Element && target.closest(WIDGET_SELECTOR) !== null;

const INTERACTIVE_SELECTOR = 'button, a[href], summary, [role="button"], [role="switch"], [role="slider"], [role="tab"], [role="option"]';

const isIdleTarget = (target: EventTarget | null): boolean => {
  if (target === null || target === document.body || target === document.documentElement) return true;
  return target instanceof Element && target.closest('[data-shortcut-scope]') !== null && target.closest(INTERACTIVE_SELECTOR) === null;
};

const isDialogOpen = (): boolean => document.querySelector('[role="dialog"][aria-modal="true"]') !== null;

const matchesKey = (event: KeyboardEvent, keys: string[]): boolean => keys.includes(event.key) || keys.includes(event.key.toLowerCase()) || keys.includes(event.code);

export const useKeyboardShortcuts = (bindings: ShortcutBinding[], { enabled = true }: UseKeyboardShortcutsOptions = {}) => {
  const bindingsRef = useRef(bindings);

  useEffect(() => {
    bindingsRef.current = bindings;
  });

  useEffect(() => {
    if (!enabled) return;

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.defaultPrevented || event.isComposing || event.altKey) return;
      if (isEditableTarget(event.target) || isDialogOpen()) return;

      const hasModifier = event.ctrlKey || event.metaKey;
      const widgetTarget = isWidgetTarget(event.target);

      for (const binding of bindingsRef.current) {
        if (Boolean(binding.withModifier) !== hasModifier) continue;
        if (!matchesKey(event, binding.keys)) continue;
        if (event.repeat && !binding.allowRepeat) continue;
        if (binding.idleOnly && !isIdleTarget(event.target)) continue;
        if (!binding.withModifier && widgetTarget && event.key.startsWith('Arrow')) continue;

        event.preventDefault();
        binding.run(event);
        return;
      }
    };

    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [enabled]);
};
