import React, { useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { IoClose } from 'react-icons/io5';
import { useDebouncedOption } from '../../hooks/use-debounced-option';
import { normalizeDecimalInput, parseDecimalInput, parseIntegerInput } from '../../utils/numeric-input';

const INPUT_CLASSES =
  'h-9 w-full border border-input bg-background px-3 text-[13px] leading-5 text-foreground placeholder:text-muted-foreground transition-colors duration-150 ease-out hover:bg-muted focus:bg-background focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background disabled:cursor-not-allowed disabled:opacity-40';

interface TextFieldProps {
  id?: string;
  value: string;
  onChange: (value: string) => void;
  placeholder?: string;
  disabled?: boolean;
  ariaLabel?: string;
  describedBy?: string;
  maxLength?: number;
  commitDelayMs?: number;
  inputRef?: React.Ref<HTMLInputElement>;
  onBlur?: () => void;
  clearable?: boolean;
  className?: string;
}

const DRAFT_KEY = 'value';

const TextField: React.FC<TextFieldProps> = ({ id, value, onChange, placeholder, disabled = false, ariaLabel, describedBy, maxLength, commitDelayMs, inputRef, onBlur, clearable = false, className = '' }) => {
  const { t } = useTranslation();
  const [draft, setDraft] = useState(value);
  const isPendingRef = useRef(false);
  const localInputRef = useRef<HTMLInputElement | null>(null);
  const isDelayed = commitDelayMs !== undefined && commitDelayMs > 0;

  const { schedule, flush, cancel } = useDebouncedOption<string>((_key, next) => {
    isPendingRef.current = false;
    onChange(next);
  }, commitDelayMs ?? 0);

  useEffect(() => {
    if (!isPendingRef.current) setDraft(value);
  }, [value]);

  const setRefs = (node: HTMLInputElement | null) => {
    localInputRef.current = node;
    if (typeof inputRef === 'function') {
      inputRef(node);
    } else if (inputRef && 'current' in inputRef) {
      (inputRef as React.MutableRefObject<HTMLInputElement | null>).current = node;
    }
  };

  const handleChange = (event: React.ChangeEvent<HTMLInputElement>) => {
    const next = event.target.value;
    if (!isDelayed) {
      onChange(next);
      return;
    }
    isPendingRef.current = true;
    setDraft(next);
    schedule(DRAFT_KEY, next);
  };

  const handleClear = () => {
    cancel();
    isPendingRef.current = false;
    setDraft('');
    onChange('');
    localInputRef.current?.focus();
  };

  const displayValue = isDelayed ? draft : value;
  const showClear = clearable && !disabled && displayValue.length > 0;

  const inputElement = (
    <input
      ref={setRefs}
      id={id}
      type="text"
      value={displayValue}
      placeholder={placeholder}
      disabled={disabled}
      maxLength={maxLength}
      aria-label={ariaLabel}
      aria-describedby={describedBy}
      autoComplete="off"
      spellCheck={false}
      onChange={handleChange}
      onBlur={() => {
        flush();
        onBlur?.();
      }}
      className={`${INPUT_CLASSES} ${showClear ? 'pr-8' : ''} ${clearable ? '' : className}`}
    />
  );

  if (!clearable) return inputElement;

  return (
    <div className={`relative ${className}`}>
      {inputElement}
      {showClear && (
        <button
          type="button"
          tabIndex={-1}
          aria-label={t('common.clear', 'Clear')}
          onMouseDown={(event) => event.preventDefault()}
          onClick={handleClear}
          className="absolute right-1 top-1/2 inline-flex h-7 w-7 -translate-y-1/2 items-center justify-center text-muted-foreground transition-colors duration-150 ease-out hover:text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
        >
          <IoClose size={14} aria-hidden="true" />
        </button>
      )}
    </div>
  );
};

interface NumberFieldProps {
  id?: string;
  value: number;
  onCommit: (value: number) => void;
  min?: number;
  max?: number;
  step?: number;
  integer?: boolean;
  suffix?: string;
  placeholder?: string;
  disabled?: boolean;
  ariaLabel?: string;
  describedBy?: string;
  className?: string;
}

export const NumberField: React.FC<NumberFieldProps> = ({ id, value, onCommit, min, max, step = 1, integer = true, suffix, placeholder, disabled = false, ariaLabel, describedBy, className = '' }) => {
  const [draft, setDraft] = useState(String(value));
  const isDirtyRef = useRef(false);

  const parse = (raw: string): number => (integer ? parseIntegerInput(raw, value, min, max) : parseDecimalInput(raw, value, min, max));

  const settle = (next: number) => {
    isDirtyRef.current = false;
    setDraft(String(next));
    if (next !== value) onCommit(next);
  };

  const commit = () => settle(parse(draft));

  const commitRef = useRef(commit);
  useEffect(() => {
    commitRef.current = commit;
  });

  useEffect(() => {
    if (!isDirtyRef.current) setDraft(String(value));
  }, [value]);

  useEffect(
    () => () => {
      if (isDirtyRef.current) commitRef.current();
    },
    []
  );

  const handleKeyDown = (event: React.KeyboardEvent<HTMLInputElement>) => {
    if (event.key === 'Enter') {
      event.currentTarget.blur();
    } else if (event.key === 'Escape') {
      isDirtyRef.current = false;
      setDraft(String(value));
    } else if (event.key === 'ArrowUp' || event.key === 'ArrowDown') {
      event.preventDefault();
      const delta = event.key === 'ArrowUp' ? step : -step;
      settle(parse(String(Number((parse(draft) + delta).toFixed(6)))));
    }
  };

  return (
    <div className={`relative ${className}`}>
      <input
        id={id}
        type="text"
        inputMode={integer ? 'numeric' : 'decimal'}
        value={draft}
        placeholder={placeholder}
        disabled={disabled}
        aria-label={ariaLabel}
        aria-describedby={describedBy}
        autoComplete="off"
        spellCheck={false}
        onChange={(event) => {
          isDirtyRef.current = true;
          setDraft(normalizeDecimalInput(event.target.value));
        }}
        onBlur={commit}
        onKeyDown={handleKeyDown}
        className={`${INPUT_CLASSES} tabular-nums ${suffix ? 'pr-10' : ''}`}
      />
      {suffix && <span className="pointer-events-none absolute inset-y-0 right-3 flex items-center text-[12px] text-muted-foreground">{suffix}</span>}
    </div>
  );
};

export default TextField;
