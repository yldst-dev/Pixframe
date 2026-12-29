import React from 'react';

interface ResizeHandleProps extends React.ComponentPropsWithoutRef<'div'> {
  panelSide: 'left' | 'right';
  label: string;
  'aria-valuenow': number;
  'aria-valuemin': number;
  'aria-valuemax': number;
}

const ResizeHandle: React.FC<ResizeHandleProps> = ({ panelSide, label, className = '', ...props }) => (
  <div
    role="separator"
    aria-orientation="vertical"
    aria-label={label}
    tabIndex={0}
    className={`absolute inset-y-0 z-20 w-1 touch-none cursor-col-resize bg-transparent transition-colors duration-150 ease-out hover:bg-foreground/20 active:bg-foreground/40 focus-visible:outline-none focus-visible:bg-foreground/40 focus-visible:ring-2 focus-visible:ring-ring ${
      panelSide === 'left' ? '-right-0.5' : '-left-0.5'
    } ${className}`}
    {...props}
  />
);

export default ResizeHandle;
