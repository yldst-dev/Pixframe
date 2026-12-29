import React from 'react';

interface IconButtonProps extends React.ComponentPropsWithRef<'button'> {
  variant?: 'primary' | 'secondary' | 'danger' | 'ghost' | 'outline';
  size?: 'sm' | 'md' | 'lg';
  children: React.ReactNode;
  tooltip?: string;
}

const BASE_CLASSES =
  'inline-flex shrink-0 items-center justify-center border transition-colors duration-150 ease-out focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background disabled:opacity-40 disabled:cursor-not-allowed';

const VARIANTS = {
  primary: 'bg-primary text-primary-foreground border-primary active:bg-primary/90',
  secondary: 'bg-secondary text-secondary-foreground border-border active:bg-muted',
  danger: 'bg-destructive text-destructive-foreground border-destructive active:bg-destructive/90',
  ghost: 'bg-transparent text-muted-foreground border-transparent active:bg-muted active:text-foreground',
  outline: 'bg-transparent text-foreground border-input active:bg-muted',
};

const SIZES = {
  sm: 'h-11 w-11',
  md: 'h-11 w-11',
  lg: 'h-12 w-12',
};

const IconButton: React.FC<IconButtonProps> = ({ variant = 'ghost', size = 'sm', className = '', children, tooltip, type = 'button', ...props }) => {
  return (
    <button type={type} className={`${BASE_CLASSES} ${VARIANTS[variant]} ${SIZES[size]} ${className}`} title={tooltip} {...props} aria-label={props['aria-label'] ?? tooltip ?? props.title}>
      {children}
    </button>
  );
};

export default IconButton;
