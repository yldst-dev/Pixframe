import React, { useId } from 'react';

export interface FieldControlIds {
  id: string;
  labelId: string;
  describedBy?: string;
}

interface FieldProps {
  label: string;
  help?: string;
  trailing?: React.ReactNode;
  children: React.ReactNode | ((ids: FieldControlIds) => React.ReactNode);
  className?: string;
}

const Field: React.FC<FieldProps> = ({ label, help, trailing, children, className = '' }) => {
  const baseId = useId();
  const ids: FieldControlIds = { id: `${baseId}-control`, labelId: `${baseId}-label`, describedBy: help ? `${baseId}-help` : undefined };

  return (
    <div className={`flex flex-col gap-1.5 ${className}`}>
      <div className="flex min-h-5 items-baseline justify-between gap-3">
        <label id={ids.labelId} htmlFor={ids.id} className="min-w-0 text-[13px] leading-5 text-foreground">
          {label}
        </label>
        {trailing !== undefined && trailing !== null && <span className="shrink-0 text-[12px] leading-4 tabular-nums text-muted-foreground">{trailing}</span>}
      </div>
      {typeof children === 'function' ? children(ids) : children}
      {help && (
        <p id={ids.describedBy} className="text-[12px] leading-4 text-muted-foreground">
          {help}
        </p>
      )}
    </div>
  );
};

export default Field;
