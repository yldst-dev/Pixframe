import React from 'react';
import { IoChevronDown } from 'react-icons/io5';

export interface SelectFieldOption {
  value: string;
  label: string;
}

interface SelectFieldProps {
  id?: string;
  value: string;
  options: SelectFieldOption[];
  onChange: (value: string) => void;
  ariaLabel?: string;
  describedBy?: string;
  disabled?: boolean;
  className?: string;
}

const SelectField: React.FC<SelectFieldProps> = ({ id, value, options, onChange, ariaLabel, describedBy, disabled = false, className = '' }) => (
  <div className={`relative ${className}`}>
    <select
      id={id}
      value={value}
      disabled={disabled}
      aria-label={ariaLabel}
      aria-describedby={describedBy}
      onChange={(event) => onChange(event.target.value)}
      className="h-9 w-full appearance-none border border-input bg-background pl-3 pr-9 text-[13px] leading-5 text-foreground transition-colors duration-150 ease-out hover:bg-muted focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background disabled:cursor-not-allowed disabled:opacity-40"
    >
      {options.map((option) => (
        <option key={option.value} value={option.value}>
          {option.label}
        </option>
      ))}
    </select>
    <IoChevronDown size={16} aria-hidden="true" className="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 text-muted-foreground" />
  </div>
);

export default SelectField;
