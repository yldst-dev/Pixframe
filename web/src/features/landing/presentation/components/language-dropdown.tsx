import React, { useEffect, useId, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { IoChevronDown, IoGlobeOutline } from 'react-icons/io5';
import type { LandingLanguageOption } from '../../domain/entities';

interface LanguageDropdownProps {
  currentLanguage: string;
  options: readonly LandingLanguageOption[];
  onSelect: (code: string) => void;
}

const LanguageDropdown: React.FC<LanguageDropdownProps> = ({ currentLanguage, options, onSelect }) => {
  const { t } = useTranslation();
  const [isOpen, setIsOpen] = useState(false);
  const containerRef = useRef<HTMLDivElement>(null);
  const triggerRef = useRef<HTMLButtonElement>(null);
  const optionRefs = useRef<(HTMLButtonElement | null)[]>([]);
  const listboxId = useId();

  const currentOption = options.find((option) => option.code === currentLanguage) ?? options[0];

  useEffect(() => {
    if (!isOpen) return;

    const handlePointerDown = (event: PointerEvent) => {
      if (event.target instanceof Node && !containerRef.current?.contains(event.target)) {
        setIsOpen(false);
      }
    };

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        event.preventDefault();
        setIsOpen(false);
        triggerRef.current?.focus();
      }
    };

    document.addEventListener('pointerdown', handlePointerDown);
    document.addEventListener('keydown', handleKeyDown);
    return () => {
      document.removeEventListener('pointerdown', handlePointerDown);
      document.removeEventListener('keydown', handleKeyDown);
    };
  }, [isOpen]);

  const handleTriggerKeyDown = (event: React.KeyboardEvent<HTMLButtonElement>) => {
    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      event.preventDefault();
      setIsOpen(true);
      const selectedIndex = Math.max(
        0,
        options.findIndex((option) => option.code === currentLanguage)
      );
      requestAnimationFrame(() => optionRefs.current[selectedIndex]?.focus());
    }
  };

  const handleOptionKeyDown = (event: React.KeyboardEvent<HTMLButtonElement>, index: number) => {
    if (event.key === 'ArrowDown') {
      event.preventDefault();
      optionRefs.current[(index + 1) % options.length]?.focus();
    } else if (event.key === 'ArrowUp') {
      event.preventDefault();
      optionRefs.current[(index - 1 + options.length) % options.length]?.focus();
    } else if (event.key === 'Home') {
      event.preventDefault();
      optionRefs.current[0]?.focus();
    } else if (event.key === 'End') {
      event.preventDefault();
      optionRefs.current[options.length - 1]?.focus();
    }
  };

  return (
    <div ref={containerRef} className="relative">
      <button
        ref={triggerRef}
        type="button"
        aria-haspopup="listbox"
        aria-expanded={isOpen}
        aria-controls={listboxId}
        aria-label={t('landing.switch-language', 'Change language')}
        onClick={() => setIsOpen((open) => !open)}
        onKeyDown={handleTriggerKeyDown}
        className="landing-control inline-flex min-h-11 min-w-[108px] items-center justify-between gap-2 border border-[#111318]/15 bg-white px-3 text-[14px] font-medium leading-5 text-[#111318] hover:bg-[#ECEEF2] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background sm:min-w-[132px] sm:px-3.5 dark:border-white/15 dark:bg-[#171A21] dark:text-[#F4F5F7] dark:hover:bg-[#222630]"
      >
        <span className="inline-flex items-center gap-2 whitespace-nowrap">
          <IoGlobeOutline size={16} aria-hidden="true" className="shrink-0" />
          <span>{currentOption.label}</span>
        </span>
        <IoChevronDown size={14} aria-hidden="true" className="landing-icon-chevron shrink-0 text-[#555B68] dark:text-[#A1A7B3]" />
      </button>

      {isOpen && (
        <div
          id={listboxId}
          role="listbox"
          aria-label={t('landing.switch-language', 'Change language')}
          className="landing-dropdown-menu absolute right-0 top-[calc(100%+6px)] z-40 min-w-[152px] border border-[#111318]/20 bg-white p-1 dark:border-white/20 dark:bg-[#171A21]"
        >
          {options.map((option, index) => {
            const isSelected = option.code === currentLanguage;
            return (
              <button
                key={option.code}
                ref={(node) => {
                  optionRefs.current[index] = node;
                }}
                type="button"
                role="option"
                aria-selected={isSelected}
                onClick={() => {
                  onSelect(option.code);
                  setIsOpen(false);
                  triggerRef.current?.focus();
                }}
                onKeyDown={(event) => handleOptionKeyDown(event, index)}
                className={`relative flex min-h-11 w-full items-center whitespace-nowrap px-3.5 text-left text-[14px] leading-5 transition-colors duration-150 ease-out focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-ring ${
                  isSelected
                    ? 'bg-[#111318] font-semibold text-white dark:bg-[#F4F5F7] dark:text-[#111318]'
                    : 'bg-transparent font-medium text-[#111318] hover:bg-[#ECEEF2] dark:text-[#F4F5F7] dark:hover:bg-[#222630]'
                }`}
              >
                <span aria-hidden="true" className={`absolute inset-y-2.5 left-0 w-[3px] bg-[#C83226] transition-opacity duration-150 ${isSelected ? 'opacity-100' : 'opacity-0'}`} />
                <span>{option.label}</span>
              </button>
            );
          })}
        </div>
      )}
    </div>
  );
};

export default LanguageDropdown;
