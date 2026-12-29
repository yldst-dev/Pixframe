import React, { useCallback, useRef } from 'react';

interface SliderProps {
  value: number;
  min: number;
  max: number;
  step?: number;
  onChange: (value: number) => void;
  className?: string;
  disabled?: boolean;
  'aria-label'?: string;
  'aria-labelledby'?: string;
  'aria-valuetext'?: string;
}

const THUMB_SIZE = 20;

const Slider: React.FC<SliderProps> = ({ value, min, max, step = 1, onChange, className = '', disabled = false, 'aria-label': ariaLabel, 'aria-labelledby': ariaLabelledBy, 'aria-valuetext': ariaValueText }) => {
  const trackRef = useRef<HTMLDivElement>(null);
  const range = max - min;
  const safeStep = step > 0 ? step : 1;
  const decimals = safeStep < 1 ? (safeStep.toString().split('.')[1]?.length ?? 0) : 0;
  const currentValue = Number.isFinite(value) ? Math.min(max, Math.max(min, value)) : min;
  const ratio = range > 0 ? (currentValue - min) / range : 0;

  const commit = useCallback(
    (nextValue: number) => {
      if (disabled) return;
      const snapped = min + Math.round((nextValue - min) / safeStep) * safeStep;
      const clamped = Math.min(max, Math.max(min, snapped));
      const next = parseFloat(clamped.toFixed(decimals));
      if (next !== currentValue) onChange(next);
    },
    [currentValue, decimals, disabled, max, min, onChange, safeStep],
  );

  const commitFromClientX = useCallback(
    (clientX: number) => {
      const track = trackRef.current;
      if (!track || range <= 0) return;
      const rect = track.getBoundingClientRect();
      const usable = rect.width - THUMB_SIZE;
      if (usable <= 0) return;
      const nextRatio = Math.min(1, Math.max(0, (clientX - rect.left - THUMB_SIZE / 2) / usable));
      commit(min + nextRatio * range);
    },
    [commit, min, range],
  );

  const handlePointerDown = (event: React.PointerEvent<HTMLDivElement>) => {
    if (disabled || event.button !== 0) return;
    event.currentTarget.setPointerCapture(event.pointerId);
    event.currentTarget.focus();
    commitFromClientX(event.clientX);
  };

  const handlePointerMove = (event: React.PointerEvent<HTMLDivElement>) => {
    if (event.currentTarget.hasPointerCapture(event.pointerId)) {
      commitFromClientX(event.clientX);
    }
  };

  const handleKeyDown = (event: React.KeyboardEvent<HTMLDivElement>) => {
    if (disabled) return;

    const largeStep = safeStep * 10;
    const deltas: Record<string, number> = {
      ArrowRight: safeStep,
      ArrowUp: safeStep,
      ArrowLeft: -safeStep,
      ArrowDown: -safeStep,
      PageUp: largeStep,
      PageDown: -largeStep,
    };

    if (event.key === 'Home') {
      commit(min);
    } else if (event.key === 'End') {
      commit(max);
    } else if (event.key in deltas) {
      commit(currentValue + deltas[event.key]);
    } else {
      return;
    }

    event.preventDefault();
  };

  return (
    <div
      role="slider"
      tabIndex={disabled ? -1 : 0}
      aria-label={ariaLabel}
      aria-labelledby={ariaLabelledBy}
      aria-valuemin={min}
      aria-valuemax={max}
      aria-valuenow={currentValue}
      aria-valuetext={ariaValueText}
      aria-disabled={disabled || undefined}
      aria-orientation="horizontal"
      onPointerDown={handlePointerDown}
      onPointerMove={handlePointerMove}
      onKeyDown={handleKeyDown}
      className={`relative flex h-11 touch-none select-none items-center focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background ${
        disabled ? 'cursor-not-allowed opacity-40' : 'cursor-pointer'
      } ${className}`}
    >
      <div ref={trackRef} className="relative h-1.5 w-full bg-input">
        <div className="absolute inset-y-0 left-0 bg-primary" style={{ width: `calc((100% - ${THUMB_SIZE}px) * ${ratio} + ${THUMB_SIZE / 2}px)` }} />
      </div>
      <div className="pointer-events-none absolute h-5 w-5 border-2 border-primary bg-background" style={{ left: `calc((100% - ${THUMB_SIZE}px) * ${ratio})` }} />
    </div>
  );
};

export default Slider;
