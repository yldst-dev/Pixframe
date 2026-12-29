import React from 'react';

interface ProgressBarProps {
  value: number;
  max: number;
  label: string;
  className?: string;
}

const ProgressBar: React.FC<ProgressBarProps> = ({ value, max, label, className = '' }) => {
  const safeMax = max > 0 ? max : 0;
  const safeValue = safeMax > 0 ? Math.min(Math.max(value, 0), safeMax) : 0;
  const percentage = safeMax > 0 ? (safeValue / safeMax) * 100 : 0;

  return (
    <div role="progressbar" aria-label={label} aria-valuemin={0} aria-valuemax={safeMax} aria-valuenow={safeValue} className={`h-1.5 w-full bg-input ${className}`}>
      <div className="h-full bg-primary" style={{ width: `${percentage}%` }} />
    </div>
  );
};

export default ProgressBar;
