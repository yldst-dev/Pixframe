import React from 'react';
import PfLoader from './pf-loader';

interface ButtonProps extends React.ComponentPropsWithRef<'button'> {
  variant?: 'primary' | 'secondary' | 'danger' | 'ghost' | 'outline';
  size?: 'sm' | 'md' | 'lg';
  isLoading?: boolean;
  children: React.ReactNode;
}

const BASE_CLASSES =
  'inline-flex items-center justify-center gap-2 whitespace-nowrap font-semibold border transition-colors duration-150 ease-out focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background disabled:opacity-40 disabled:cursor-not-allowed';

const VARIANTS = {
  primary: 'bg-primary text-primary-foreground border-primary active:bg-primary/90',
  secondary: 'bg-secondary text-secondary-foreground border-border active:bg-muted',
  danger: 'bg-destructive text-destructive-foreground border-destructive active:bg-destructive/90',
  ghost: 'bg-transparent text-foreground border-transparent active:bg-muted',
  outline: 'bg-transparent text-foreground border-input active:bg-muted',
};

const SIZES = {
  sm: 'h-11 px-3 text-xs',
  md: 'h-11 px-4 text-[13px]',
  lg: 'h-12 px-6 text-sm',
};

const Button: React.FC<ButtonProps> = ({ variant = 'secondary', size = 'md', className = '', isLoading = false, disabled, type = 'button', children, ...props }) => (
  <button type={type} className={`${BASE_CLASSES} ${VARIANTS[variant]} ${SIZES[size]} ${className}`} disabled={disabled || isLoading} aria-busy={isLoading || undefined} {...props}>
    {isLoading && <PfLoader className="h-4 w-4" />}
    {children}
  </button>
);

export default Button;
