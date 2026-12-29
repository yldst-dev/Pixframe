import React, { useId } from 'react';

interface ToggleProps {
  checked: boolean;
  onChange: (checked: boolean) => void;
  label?: string;
  description?: string;
  disabled?: boolean;
  size?: 'sm' | 'md';
  id?: string;
  'aria-label'?: string;
  'aria-labelledby'?: string;
}

const SIZES = {
  sm: { track: 'h-5 w-8', thumb: 'h-3 w-3', shift: 'translate-x-3' },
  md: { track: 'h-6 w-10', thumb: 'h-4 w-4', shift: 'translate-x-4' },
};

const Toggle: React.FC<ToggleProps> = ({ checked, onChange, label, description, disabled = false, size = 'md', id, 'aria-label': ariaLabel, 'aria-labelledby': ariaLabelledBy }) => {
  const generatedId = useId();
  const switchId = id ?? `${generatedId}-switch`;
  const labelId = `${generatedId}-label`;
  const descriptionId = `${generatedId}-description`;
  const currentSize = SIZES[size];

  return (
    <div className="flex min-h-11 items-center gap-3 py-1">
      <button
        type="button"
        role="switch"
        id={switchId}
        aria-checked={checked}
        aria-label={label ? undefined : ariaLabel}
        aria-labelledby={label ? labelId : ariaLabelledBy}
        aria-describedby={description ? descriptionId : undefined}
        disabled={disabled}
        onClick={() => onChange(!checked)}
        className={`relative inline-flex shrink-0 border-2 before:absolute before:-inset-x-2 before:-inset-y-3 before:content-[''] transition-colors duration-150 ease-out focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background disabled:cursor-not-allowed disabled:opacity-40 ${currentSize.track} ${
          checked ? 'border-primary bg-primary' : 'border-muted-foreground bg-background'
        }`}
      >
        <span
          className={`pointer-events-none absolute left-[2px] top-[2px] transition-transform duration-150 ease-out ${currentSize.thumb} ${checked ? `${currentSize.shift} bg-primary-foreground` : 'translate-x-0 bg-muted-foreground'}`}
        />
      </button>

      {(label || description) && (
        <div className="min-w-0 flex-1">
          {label && (
            <label id={labelId} htmlFor={switchId} className={`block select-none text-[13px] font-normal leading-5 text-foreground ${disabled ? 'cursor-not-allowed opacity-40' : 'cursor-pointer'}`}>
              {label}
            </label>
          )}
          {description && (
            <p id={descriptionId} className="select-none text-xs leading-4 text-muted-foreground">
              {description}
            </p>
          )}
        </div>
      )}
    </div>
  );
};

export default Toggle;
