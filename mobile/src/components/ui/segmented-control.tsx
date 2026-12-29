import React, { useRef } from 'react';

export interface SegmentedOption<T extends string> {
  value: T;
  label: React.ReactNode;
  disabled?: boolean;
  id?: string;
  controls?: string;
}

interface SegmentedControlProps<T extends string> {
  options: SegmentedOption<T>[];
  value: T | null;
  onChange: (value: T) => void;
  ariaLabel?: string;
  ariaLabelledBy?: string;
  semantics?: 'radiogroup' | 'tablist';
  size?: 'sm' | 'md';
  fullWidth?: boolean;
  disabled?: boolean;
  className?: string;
}

const ITEM_CLASSES =
  'relative flex min-w-0 flex-1 items-center justify-center whitespace-nowrap border-l border-border px-3 text-[13px] leading-5 font-semibold transition-colors duration-150 ease-out first:border-l-0 focus-visible:z-10 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background disabled:cursor-not-allowed disabled:opacity-40';

const SIZES = {
  sm: 'h-11',
  md: 'h-11',
};

function SegmentedControl<T extends string>({ options, value, onChange, ariaLabel, ariaLabelledBy, semantics = 'radiogroup', size = 'md', fullWidth = true, disabled = false, className = '' }: SegmentedControlProps<T>) {
  const buttonRefs = useRef<(HTMLButtonElement | null)[]>([]);
  const isTabs = semantics === 'tablist';
  const selectedIndex = options.findIndex((option) => option.value === value);
  const firstEnabledIndex = options.findIndex((option) => !option.disabled);
  const tabStopIndex = selectedIndex >= 0 && !options[selectedIndex].disabled ? selectedIndex : firstEnabledIndex;

  const move = (from: number, step: 1 | -1) => {
    for (let offset = 1; offset <= options.length; offset += 1) {
      const index = (from + step * offset + options.length * offset) % options.length;
      if (!options[index].disabled) {
        onChange(options[index].value);
        buttonRefs.current[index]?.focus();
        return;
      }
    }
  };

  const jump = (index: number) => {
    if (index >= 0 && !options[index].disabled) {
      onChange(options[index].value);
      buttonRefs.current[index]?.focus();
    }
  };

  const handleKeyDown = (event: React.KeyboardEvent<HTMLDivElement>) => {
    if (disabled) return;
    const from = buttonRefs.current.findIndex((button) => button === document.activeElement);
    if (from < 0) return;

    const isNext = event.key === 'ArrowRight' || (!isTabs && event.key === 'ArrowDown');
    const isPrevious = event.key === 'ArrowLeft' || (!isTabs && event.key === 'ArrowUp');

    if (isNext || isPrevious) {
      event.preventDefault();
      move(from, isNext ? 1 : -1);
    } else if (event.key === 'Home') {
      event.preventDefault();
      jump(firstEnabledIndex);
    } else if (event.key === 'End') {
      event.preventDefault();
      jump(options.map((option) => !option.disabled).lastIndexOf(true));
    }
  };

  return (
    <div role={semantics} aria-label={ariaLabel} aria-labelledby={ariaLabelledBy} aria-disabled={disabled || undefined} onKeyDown={handleKeyDown} className={`${fullWidth ? 'flex w-full' : 'inline-flex'} border border-input bg-background ${SIZES[size]} ${className}`}>
      {options.map((option, index) => {
        const isSelected = index === selectedIndex;
        return (
          <button
            key={option.value}
            ref={(element) => {
              buttonRefs.current[index] = element;
            }}
            id={option.id}
            type="button"
            role={isTabs ? 'tab' : 'radio'}
            aria-selected={isTabs ? isSelected : undefined}
            aria-checked={isTabs ? undefined : isSelected}
            aria-controls={option.controls}
            tabIndex={index === tabStopIndex ? 0 : -1}
            disabled={disabled || option.disabled}
            onClick={() => onChange(option.value)}
            className={`${ITEM_CLASSES} ${isSelected ? 'bg-primary text-primary-foreground' : 'bg-background text-foreground active:bg-muted'}`}
          >
            {option.label}
          </button>
        );
      })}
    </div>
  );
}

export default SegmentedControl;
